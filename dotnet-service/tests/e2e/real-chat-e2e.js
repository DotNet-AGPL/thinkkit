// 真实模型验收：需在「AI 模型配置」中已有可用通道（本脚本不读写任何 Key）
// 用法：BASE=http://127.0.0.1:5199 node real-chat-e2e.js
const puppeteer = require('puppeteer-core')
const fs = require('fs')

const BASE = process.env.BASE || 'http://127.0.0.1:5080'
const EDGE = [
  process.env.EDGE_PATH,
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  '/usr/bin/microsoft-edge',
  '/usr/bin/google-chrome'
].filter(Boolean).find((p) => fs.existsSync(p))
if (!EDGE) {
  console.error('未找到浏览器，请设置 EDGE_PATH')
  process.exit(2)
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
let pass = 0
let fail = 0
const check = (name, ok, detail = '') => {
  if (ok) {
    pass++
    console.log(`PASS  ${name}${detail ? '  -> ' + detail : ''}`)
  } else {
    fail++
    console.log(`FAIL  ${name}${detail ? '  -> ' + detail : ''}`)
  }
}

async function main() {
  const browser = await puppeteer.launch({
    executablePath: EDGE,
    headless: true,
    args: ['--no-sandbox', '--disable-gpu', '--window-size=1440,900']
  })
  const page = await browser.newPage()
  await page.setViewport({ width: 1440, height: 900 })
  const errors = []
  page.on('pageerror', (e) => errors.push('pageerror: ' + e.message))
  page.on('console', (m) => {
    if (m.type() === 'error' && !/Failed to load resource/.test(m.text())) {
      errors.push('console: ' + m.text().slice(0, 160))
    }
  })

  // 登录
  await page.goto(BASE + '/static/', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('input[placeholder="请输入用户名"]', { timeout: 20000 })
  await page.type('input[placeholder="请输入用户名"]', 'admin')
  await page.type('input[placeholder="请输入密码"]', '123456')
  await page.evaluate(() =>
    [...document.querySelectorAll('button')]
      .find((b) => b.textContent.replace(/\s/g, '').includes('登录'))
      ?.click()
  )
  await page.waitForFunction(() => !document.querySelector('input[placeholder="请输入用户名"]'), { timeout: 30000 })

  // 提问
  await page.goto(BASE + '/static/ai/AiAssistant', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('textarea[placeholder^="输入问题"]', { timeout: 30000 })
  const question = '系统里有多少个用户？'
  await page.type('textarea[placeholder^="输入问题"]', question)
  await page.keyboard.press('Enter')

  // 等待助手气泡内容出现且流式结束（最多 150s）
  let answer = ''
  let toolText = ''
  for (let i = 0; i < 150; i++) {
    await sleep(1000)
    const state = await page.evaluate(() => {
      const bubbles = [...document.querySelectorAll('.message.assistant .bubble')]
      const last = bubbles[bubbles.length - 1]
      return {
        text: last?.innerText || '',
        streaming: !!document.querySelector('.message.assistant .bubble-meta') ? false : true,
        hasStopBtn: [...document.querySelectorAll('button')].some((b) => b.textContent.trim() === '停止'),
        toolCalls: document.querySelectorAll('.message.assistant .tool-call').length
      }
    })
    answer = state.text
    toolText = state.toolCalls > 0 ? `${state.toolCalls} 次工具调用` : ''
    if (answer && !state.hasStopBtn) break
  }

  check('助手返回了内容', answer.length > 0, answer.replace(/\s+/g, ' ').slice(0, 80))
  check('回答不是错误提示', !/请求失败|未配置模型通道|AI 服务暂时不可用/.test(answer), answer.slice(0, 40))
  check('渲染了工具调用明细', toolText.length > 0, toolText)
  check('回答含数字或明确结论', /[0-9]|没有|个/.test(answer))

  // 气泡元信息（耗时）
  const meta = await page.evaluate(() => document.querySelector('.message.assistant .bubble-meta')?.innerText.trim() || '')
  check('显示耗时元信息', meta.length > 0, meta.replace(/\s+/g, ' ').slice(0, 40))

  // 会话列表出现本次会话
  const sessionCount = await page.evaluate(() => document.querySelectorAll('.ai-sessions .session-item, .ai-sessions .session').length)
  check('会话列表已生成记录', sessionCount >= 1, `会话数=${sessionCount}`)

  await page.screenshot({ path: process.env.TEMP + '\\ai-chat.png', fullPage: true })
  console.log('截图:', process.env.TEMP + '\\ai-chat.png')

  // AI 运维：记录列表应有数据 + 工具调用可展开
  await page.goto(BASE + '/static/ai/AiOps', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForFunction(() => document.body.innerText.includes('AI 运维'), { timeout: 30000 })
  await sleep(2000)
  const rows = await page.evaluate(() => {
    const table = [...document.querySelectorAll('.el-table')][0]
    return table ? table.querySelectorAll('.el-table__body tbody tr').length : 0
  })
  check('AI 运维记录列表有数据', rows >= 1, `行数=${rows}`)

  check('前端运行时无 JS 错误', errors.length === 0, errors.slice(0, 2).join(' | '))

  await browser.close()
  console.log(`\n真实模型验收: ${pass}/${pass + fail}`)
  process.exit(fail === 0 ? 0 : 1)
}

main().catch((e) => {
  console.error('测试异常:', e.message)
  process.exit(1)
})
