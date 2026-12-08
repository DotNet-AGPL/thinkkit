// 多轮上下文记忆验收：指代追问 → 新对话清空 → 切回历史继续追问
// 前置：有可用模型通道；脚本会临时创建 3 条公告（类型 NOTICE，其中 1 条置顶），结束后删除
// 用法：BASE=http://127.0.0.1:5080 node memory-e2e.js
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
  console.error('未找到浏览器，请设置 EDGE_PATH 指向 Chrome/Edge 可执行文件')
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

const stamp = Date.now().toString().slice(-6)
const seed = [
  { title: `E2E 记忆测试A-${stamp}`, content: '正文A：本周系统升级，周五 22:00 停机维护。', isTop: true },
  { title: `E2E 记忆测试B-${stamp}`, content: '正文B：新版操作手册已发布，请及时下载。', isTop: false },
  { title: `E2E 记忆测试C-${stamp}`, content: '正文C：办公区网络调整，请使用新网关。', isTop: false }
]

/** 发送问题并等回答完成（以 bubble-meta 出现为准） */
async function askAndWait(page, question) {
  const before = await page.$$eval('.bubble', (els) => els.length)

  await page.type('textarea[placeholder^="输入问题"]', question)
  await page.keyboard.down('Enter')
  await page.keyboard.up('Enter')

  let text = ''
  for (let i = 0; i < 120 && !text; i++) {
    await sleep(1000)
    text = await page.evaluate((before) => {
      const bubbles = [...document.querySelectorAll('.bubble')]
      const last = bubbles[bubbles.length - 1]
      if (!last || bubbles.length < before + 2) return ''
      const finished = !!last.querySelector('.bubble-meta')
      const content = last.innerText.replace(/\s+/g, ' ').trim()
      return finished && content.length > 20 ? content : ''
    }, before)
  }
  return text
}

async function main() {
  // ---------- 0. 准备数据 ----------
  const login = await fetch(BASE + '/api/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ loginName: 'admin', password: '123456' })
  }).then((r) => r.json())
  const token = login?.data?.token
  if (!token) {
    console.error('管理员登录失败，无法准备测试数据')
    process.exit(2)
  }
  const auth = { 'Content-Type': 'application/json', Authorization: 'Bearer ' + token }

  const createdCodes = []
  for (const item of seed) {
    const res = await fetch(BASE + '/api/notice/manage', {
      method: 'POST',
      headers: auth,
      body: JSON.stringify({
        title: item.title,
        content: item.content,
        noticeType: 'NOTICE',
        level: 'NORMAL',
        isTop: item.isTop,
        status: true,
        sort: 0
      })
    }).then((r) => r.json())
    const code = res?.data?.code ?? res?.data
    if (code) createdCodes.push(code)
  }
  check('准备 3 条公告数据', createdCodes.length === 3, createdCodes.join(','))

  const browser = await puppeteer.launch({ executablePath: EDGE, headless: true, args: ['--no-sandbox', '--disable-gpu'] })
  const page = await browser.newPage()
  await page.setViewport({ width: 1440, height: 900 })

  const errors = []
  page.on('pageerror', (e) => errors.push('pageerror: ' + e.message))
  page.on('console', (m) => {
    if (m.type() === 'error' && !/Failed to load resource/.test(m.text())) errors.push('console: ' + m.text().slice(0, 160))
  })

  await page.goto(BASE + '/static/', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('input[placeholder="请输入用户名"]', { timeout: 20000 })
  await page.type('input[placeholder="请输入用户名"]', 'admin')
  await page.type('input[placeholder="请输入密码"]', '123456')
  await page.evaluate(() => [...document.querySelectorAll('button')].find((b) => b.textContent.replace(/\s/g, '').includes('登录'))?.click())
  await page.waitForFunction(() => !document.querySelector('input[placeholder="请输入用户名"]'), { timeout: 30000 })

  await page.goto(BASE + '/static/ai/AiAssistant', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForFunction(() => document.body.innerText.includes('智能助手'), { timeout: 30000 })
  await sleep(1500)

  // ---------- 1. 两轮：第二轮只用指代 ----------
  const first = await askAndWait(page, '类型是通知的公告有哪些？')
  check('第 1 轮回答含公告信息', /公告|E2E/.test(first), first.slice(0, 60))

  const second = await askAndWait(page, '这些公告的正文分别是什么？')
  check('第 2 轮指代追问有回答', second.length > 20, second.slice(0, 60))
  check('第 2 轮给出正文内容', /正文[ABC]/.test(second), second.slice(0, 60))

  // 用接口回查第 2 轮真正的工具参数，确认沿用了上一轮条件（比字面匹配稳）
  const toolArgs = await page.evaluate(async () => {
    const token = sessionStorage.getItem('token') || localStorage.getItem('token')
    const list = await fetch('/api/ai/logs?page=1&size=1', { headers: { Authorization: 'Bearer ' + token } }).then((r) => r.json())
    const id = list?.data?.records?.[0]?.id
    if (!id) return ''
    const detail = await fetch('/api/ai/logs/' + id, { headers: { Authorization: 'Bearer ' + token } }).then((r) => r.json())
    return detail?.data?.toolCalls || ''
  })
  check(
    '第 2 轮工具参数沿用上一轮条件',
    /notice/i.test(toolArgs) && /noticeType|NOTICE|通知/.test(toolArgs),
    toolArgs.replace(/\s+/g, ' ').slice(0, 90)
  )

  // ---------- 2. 新对话：消息区清空 ----------
  await page.evaluate(() => [...document.querySelectorAll('.header-right button')].find((b) => b.textContent.includes('新对话'))?.click())
  await sleep(1500)
  const cleared = await page.$$eval('.bubble', (els) => els.length)
  check('新对话清空对话区', cleared === 0, `bubbles=${cleared}`)

  // ---------- 3. 切回历史会话：消息恢复且记忆仍有效 ----------
  await page.evaluate(() => {
    const item = document.querySelector('.ai-sessions .session')
    item && item.dispatchEvent(new MouseEvent('click', { bubbles: true }))
  })
  await sleep(2500)
  const restored = await page.$$eval('.bubble', (els) => els.length)
  check('切回历史会话恢复 4 条消息', restored === 4, `bubbles=${restored}`)

  const third = await askAndWait(page, '刚才那些公告里有几条是置顶的？')
  check('历史会话里继续追问仍有上下文', third.length > 10 && /置顶|1/.test(third), third.slice(0, 60))

  console.log('\n前端运行时错误数:', errors.length)
  errors.slice(0, 3).forEach((e) => console.log('  -', e))

  await browser.close()

  // ---------- 4. 清理数据 ----------
  for (const code of createdCodes) {
    await fetch(BASE + '/api/notice/manage/code/' + code, { method: 'DELETE', headers: auth })
  }
  console.log('已清理测试公告:', createdCodes.length)

  console.log(`\n汇总: 通过 ${pass} / ${pass + fail}${fail ? ' 失败项: ' + fail : ''}`)
  process.exit(fail === 0 && errors.length === 0 ? 0 : 1)
}

main().catch((e) => { console.error('测试异常:', e.message); process.exit(1) })
