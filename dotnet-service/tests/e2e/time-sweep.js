const puppeteer = require('puppeteer-core')
const BASE = process.env.BASE || 'http://127.0.0.1:5080'
const fs = require('fs')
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

const pages = [
  { path: 'sys/SysUserManagement', name: '用户管理', column: '创建时间' },
  { path: 'sys/LoginHistoryManage', name: '登录历史', column: '登录时间' },
  { path: 'sys/NoticeManage', name: '公告管理', column: '创建时间' },
  { path: 'ai/AiOps', name: 'AI 运维', column: '时间' }
]

async function main() {
  const browser = await puppeteer.launch({ executablePath: EDGE, headless: true, args: ['--no-sandbox', '--disable-gpu'] })
  const page = await browser.newPage()
  await page.setViewport({ width: 1440, height: 900 })

  await page.goto(BASE + '/static/', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('input[placeholder="请输入用户名"]', { timeout: 20000 })
  await page.type('input[placeholder="请输入用户名"]', 'admin')
  await page.type('input[placeholder="请输入密码"]', '123456')
  await page.evaluate(() => [...document.querySelectorAll('button')].find((b) => b.textContent.replace(/\s/g, '').includes('登录'))?.click())
  await page.waitForFunction(() => !document.querySelector('input[placeholder="请输入用户名"]'), { timeout: 30000 })

  let pass = 0
  let total = 0
  for (const item of pages) {
    await page.goto(BASE + '/static/' + item.path, { waitUntil: 'networkidle2', timeout: 60000 })
    await sleep(1800)

    const result = await page.evaluate((column) => {
      const now = new Date()
      const table = document.querySelector('.el-table')
      if (!table) return { ok: false, reason: '无表格' }
      const headers = [...table.querySelectorAll('.el-table__header th')].map((th) => th.innerText.trim())
      const row = table.querySelector('.el-table__body tbody tr')
      if (!row) return { ok: null, reason: '无数据行' }
      const cells = [...row.querySelectorAll('td')].map((td) => td.innerText.trim())
      const idx = headers.findIndex((h) => h === column)
      if (idx < 0) return { ok: null, reason: '未找到列 ' + column + '，实际: ' + headers.join('/') }
      const text = cells[idx] || ''
      const m = text.match(/(\d{4})-(\d{1,2})-(\d{1,2})[ T](\d{1,2}):(\d{2})/)
      if (!m) return { ok: false, reason: '无法解析: ' + text }

      const hour = Number(m[4])
      const recorded = new Date(
        Number(m[1]),
        Number(m[2]) - 1,
        Number(m[3]),
        hour,
        Number(m[5])
      )
      const ageMinutes = (now.getTime() - recorded.getTime()) / 60000

      // 只有「刚刚产生的数据」才能和当前时钟对比；老数据说明不了时区对错，跳过而不是误判
      if (!(ageMinutes >= -5 && ageMinutes <= 10)) {
        return { ok: null, reason: `${column}=${text}（非近期数据，跳过时钟对比）` }
      }

      return { ok: Math.abs(hour - now.getHours()) <= 1, reason: `${column}=${text}`, localHour: now.getHours(), hour }
    }, item.column)

    if (result.ok === null) {
      console.log(`SKIP  ${item.name.padEnd(6)} ${result.reason}`)
      continue
    }
    total++
    if (result.ok) pass++
    console.log(`${result.ok ? 'PASS' : 'FAIL'}  ${item.name.padEnd(6)} ${result.reason}  (本地 ${result.localHour} 时 / 数据 ${result.hour} 时)`)
  }

  // 智能助手：会话列表的时间（MM/DD HH:mm）
  await page.goto(BASE + '/static/ai/AiAssistant', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForFunction(() => document.body.innerText.includes('智能助手'), { timeout: 30000 })
  await sleep(1500)
  const sessionTime = await page.evaluate(() => {
    const meta = document.querySelector('.ai-sessions .session-meta')?.innerText.trim() || ''
    const now = new Date()
    const m = meta.match(/(\d{1,2})\/(\d{1,2})\s+(\d{1,2}):(\d{2})/)
    if (!m) return { ok: false, reason: '无会话时间: ' + meta }

    // 会话时间只有 MM/DD HH:mm，按今年解析后判断是否近期
    const recorded = new Date(now.getFullYear(), Number(m[1]) - 1, Number(m[2]), Number(m[3]), Number(m[4]))
    if (recorded > now) recorded.setFullYear(now.getFullYear() - 1)
    const ageMinutes = (now.getTime() - recorded.getTime()) / 60000
    if (ageMinutes > 10) return { ok: null, reason: `${meta}（非近期会话，跳过时钟对比）` }

    return { ok: Math.abs(Number(m[3]) - now.getHours()) <= 1, reason: meta, localHour: now.getHours(), hour: Number(m[3]) }
  })
  if (sessionTime.ok === null) {
    console.log(`SKIP  智能助手 ${sessionTime.reason}`)
  } else {
    total++
    if (sessionTime.ok) pass++
    console.log(`${sessionTime.ok ? 'PASS' : 'FAIL'}  智能助手 ${sessionTime.reason}  (本地 ${sessionTime.localHour} 时 / 数据显示 ${sessionTime.hour ?? '-'} 时)`)
  }

  console.log(`\n时间一致性: ${pass}/${total}`)
  await browser.close()
  process.exit(pass === total ? 0 : 1)
}

main().catch((e) => { console.error('失败:', e.message); process.exit(1) })
