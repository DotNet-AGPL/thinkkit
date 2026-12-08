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

async function main() {
  const browser = await puppeteer.launch({ executablePath: EDGE, headless: true, args: ['--no-sandbox', '--disable-gpu'] })
  const page = await browser.newPage()
  await page.setViewport({ width: 1440, height: 900 })

  const errors = []
  page.on('pageerror', (e) => errors.push('pageerror: ' + e.message))
  page.on('console', (m) => {
    if (m.type() === 'error') errors.push('console: ' + m.text().slice(0, 160))
  })

  await page.goto(BASE + '/static/', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('input[placeholder="请输入用户名"]', { timeout: 20000 })
  await page.type('input[placeholder="请输入用户名"]', 'admin')
  await page.type('input[placeholder="请输入密码"]', '123456')
  await page.evaluate(() => [...document.querySelectorAll('button')].find((b) => b.textContent.replace(/\s/g, '').includes('登录'))?.click())
  await page.waitForFunction(() => !document.querySelector('input[placeholder="请输入用户名"]'), { timeout: 30000 })

  // 模拟「清库/换账号后前端仍持有旧会话 ID」
  const stale = 'ses_000000000000000000000000'
  await page.goto(BASE + '/static/ai/AiAssistant', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForFunction(() => document.body.innerText.includes('智能助手'), { timeout: 30000 })
  await page.evaluate((id) => sessionStorage.setItem('ai_session_id', id), stale)
  await page.reload({ waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForFunction(() => document.body.innerText.includes('智能助手'), { timeout: 30000 })
  await sleep(1500)

  const restored = await page.evaluate(() => sessionStorage.getItem('ai_session_id'))
  check('失效的会话 ID 已被带入页面', restored === stale, restored)

  await page.type('textarea[placeholder^="输入问题"]', '现在有哪些用户？')
  await page.keyboard.down('Enter')
  await page.keyboard.up('Enter')

  let answer = ''
  for (let i = 0; i < 90 && !answer; i++) {
    await sleep(1000)
    answer = await page.evaluate(() => {
      const bubbles = [...document.querySelectorAll('.bubble')]
      const last = bubbles[bubbles.length - 1]
      if (!last) return ''
      const content = last.innerText.replace(/\s+/g, ' ').trim()
      const finished = !!last.querySelector('.bubble-meta')
      return finished && content.length > 10 ? content : ''
    })
  }

  check('失效会话不再报 403', !/会话不存在|无权访问|请求失败/.test(answer), answer.slice(0, 60))
  check('仍然得到真实回答', /用户|ADMIN/.test(answer), answer.slice(0, 60))

  const newId = await page.evaluate(() => sessionStorage.getItem('ai_session_id'))
  check('会话 ID 已换成服务端下发的新会话', !!newId && newId !== stale, newId)

  await sleep(1500)
  const inList = await page.evaluate(
    (id) => [...document.querySelectorAll('.ai-sessions .session')].length > 0,
    newId
  )
  check('新会话出现在历史列表', inList)

  console.log('\n前端运行时错误数:', errors.length)
  errors.slice(0, 3).forEach((e) => console.log('  -', e))
  console.log(`\n汇总: 通过 ${pass} / ${pass + fail}${fail ? ' 失败项: ' + fail : ''}`)

  await browser.close()
  process.exit(fail === 0 && errors.length === 0 ? 0 : 1)
}

main().catch((e) => {
  console.error('测试异常:', e.message)
  process.exit(1)
})
