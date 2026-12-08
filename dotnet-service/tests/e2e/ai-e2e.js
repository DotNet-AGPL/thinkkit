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

const results = []
const check = (name, ok, detail = '') => {
  results.push({ name, ok, detail })
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  -> ' + detail : ''}`)
}

async function login(page, user = 'admin', pwd = '123456') {
  await page.goto(BASE + '/static/', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('input[placeholder="请输入用户名"]', { timeout: 20000 })
  await page.type('input[placeholder="请输入用户名"]', user)
  await page.type('input[placeholder="请输入密码"]', pwd)
  await page.evaluate(() => {
    const btn = [...document.querySelectorAll('button')].find((b) => b.textContent.replace(/\s/g, '').includes('登录'))
    btn && btn.click()
  })
  await page.waitForFunction(() => !document.querySelector('input[placeholder="请输入用户名"]'), { timeout: 30000 })
}

async function gotoAi(page, path) {
  await page.goto(BASE + '/static/' + path, { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForFunction(() => !!document.querySelector('.ai-page') || !!document.querySelector('.ops-page'), { timeout: 30000 })
  await sleep(1200)
}

async function main() {
  const browser = await puppeteer.launch({
    executablePath: EDGE, headless: true,
    args: ['--no-sandbox', '--disable-gpu', '--window-size=1440,900']
  })
  const page = await browser.newPage()
  await page.setViewport({ width: 1440, height: 900 })
  const errors = []
  page.on('pageerror', (e) => errors.push('pageerror: ' + e.message))
  page.on('console', (m) => { if (m.type() === 'error') errors.push('console: ' + m.text().slice(0, 160)) })

  await login(page)

  // ============ 1. AI 运维 ============
  await gotoAi(page, 'ai/AiOps')
  const cards = await page.evaluate(() =>
    [...document.querySelectorAll('.stat-card')].map((c) => (c.querySelector('.stat-label')?.textContent || '') + '=' + (c.querySelector('.stat-value')?.textContent || '')))
  check('运维页统计卡片渲染', cards.length === 7, cards.join(' | '))

  const logRows = await page.evaluate(() => document.querySelectorAll('.log-table .el-table__body tbody tr').length)
  check('运维页对话记录有数据', logRows > 0, `行数=${logRows}`)

  // 关键词筛选
  await page.evaluate(() => {
    const input = [...document.querySelectorAll('.filters input')].find((i) => i.placeholder === '问题关键词')
    if (input) { input.value = '用户'; input.dispatchEvent(new Event('input', { bubbles: true })) }
  })
  await page.evaluate(() => [...document.querySelectorAll('.filters button')].find((b) => b.textContent.includes('查询'))?.click())
  await sleep(1500)
  const filtered = await page.evaluate(() => document.querySelectorAll('.log-table .el-table__body tbody tr').length)
  check('关键词筛选生效', filtered > 0 && filtered <= logRows, `筛选后=${filtered}`)

  // 工具清单
  await page.evaluate(() => [...document.querySelectorAll('.el-tabs__item')].find((t) => t.textContent.includes('工具清单'))?.click())
  await sleep(1200)
  const toolRows = await page.evaluate(() => {
    const pane = [...document.querySelectorAll('.el-tab-pane')].find((p) => p.textContent.includes('聚合名'))
    return pane ? pane.querySelectorAll('.el-table__body tbody tr').length : -1
  })
  check('工具清单 7 条', toolRows === 7, `行数=${toolRows}`)

  // 详情弹窗
  await page.evaluate(() => [...document.querySelectorAll('.el-tabs__item')].find((t) => t.textContent.includes('对话记录'))?.click())
  await sleep(800)
  await page.evaluate(() => document.querySelector('.log-table .el-table__body tbody tr')?.click())
  await page.waitForSelector('.detail-body', { timeout: 10000 })
  await sleep(800)
  const detailInfo = await page.evaluate(() => {
    const body = document.querySelector('.detail-body')
    return {
      hasQuestion: body?.innerText.includes('问题') ?? false,
      hasAnswer: body?.innerText.includes('回答') ?? false,
      hasMd: !!body?.querySelector('.md')
    }
  })
  check('详情弹窗打开', detailInfo.hasQuestion && detailInfo.hasAnswer, JSON.stringify(detailInfo))
  check('详情回答渲染', detailInfo.hasMd)
  await page.evaluate(() => document.querySelector('.el-dialog__headerbtn')?.click())
  await sleep(600)

  // 导出 CSV
  const fs = require('fs')
  const path = require('path')
  const os = require('os')
  const downloadDir = path.join(os.tmpdir(), 'ai-e2e-download')
  fs.mkdirSync(downloadDir, { recursive: true })
  for (const f of fs.readdirSync(downloadDir)) fs.unlinkSync(path.join(downloadDir, f))
  const cdp = await page.createCDPSession()
  await cdp.send('Page.setDownloadBehavior', { behavior: 'allow', downloadPath: downloadDir })
  await page.evaluate(() => [...document.querySelectorAll('.header-right button')].find((b) => b.textContent.includes('导出'))?.click())
  await sleep(3000)
  const csvFiles = fs.readdirSync(downloadDir).filter((f) => f.endsWith('.csv'))
  check('导出 CSV', csvFiles.length === 1, csvFiles.join(','))

  // ============ 2. 智能助手 ============
  await gotoAi(page, 'ai/AiAssistant')
  const before = await page.$$eval('.ai-sessions .session', (els) => els.length)
  const beforeFirst = await page
    .$eval('.ai-sessions .session .session-title', (el) => el.textContent.trim())
    .catch(() => '')

  await page.type('.ai-input textarea', '用表格列出所有用户的编码、昵称和状态')
  await page.evaluate(() => [...document.querySelectorAll('.ai-input button')].find((b) => b.textContent.includes('发送'))?.click())
  await page.waitForFunction(() => !!document.querySelector('.bubble-meta .meta-text'), { timeout: 120000 })
  await sleep(1000)

  const answer = await page.evaluate(() => {
    const md = document.querySelector('.message.assistant .md')
    const table = md?.querySelector('table')
    return {
      hasTable: !!table,
      rows: table ? table.querySelectorAll('tbody tr').length : 0,
      duration: document.querySelector('.bubble-meta .meta-text')?.textContent?.trim(),
      toolsShown: document.querySelector('.tool-calls .el-collapse-item__header')?.textContent?.trim()
    }
  })
  check('回答渲染 Markdown 表格', answer.hasTable && answer.rows > 0, `行数=${answer.rows}`)
  check('回答显示耗时', /耗时/.test(answer.duration || ''), answer.duration)
  check('工具调用明细可见', /工具调用/.test(answer.toolsShown || ''), answer.toolsShown)

  const afterAsk = await page.$$eval('.ai-sessions .session', (els) => els.length)
  // 列表满页（20 条）时数量不会增长，改为「首条会话变了」——新会话总在最上面
  const firstSession = await page.$eval('.ai-sessions .session .session-title', (el) => el.textContent.trim())
  check('新会话进入列表', afterAsk > before || firstSession !== beforeFirst, `${beforeFirst} -> ${firstSession}`)

  // 自动标题：失败时会回落到首问原文，因此以「首条标题 != 刚问的问题」作为判定
  const askedQuestion = '用表格列出所有用户的编码、昵称和状态'
  let autoTitle = ''
  for (let i = 0; i < 15; i++) {
    await sleep(1000)
    autoTitle = await page.$eval('.ai-sessions .session-title', (e) => e.textContent.trim())
    const listed = await page.$$eval('.ai-sessions .session', (els) => els.length)
    if (autoTitle !== askedQuestion && listed >= afterAsk) break
  }
  check('自动标题无需刷新即生效', autoTitle !== askedQuestion, autoTitle)

  // 置顶（等列表稳定后点击，并轮询等待置顶标记）
  await sleep(1500)
  await page.evaluate(() => {
    const btn = document.querySelector('.ai-sessions .session .session-actions button')
    btn && btn.dispatchEvent(new MouseEvent('click', { bubbles: true }))
  })
  await page.waitForNetworkIdle({ timeout: 5000 }).catch(() => {})
  let pinned = false
  for (let i = 0; i < 12 && !pinned; i++) {
    await sleep(500)
    pinned = await page.evaluate(() => !!document.querySelector('.ai-sessions .session .pin-mark'))
  }
  check('会话置顶生效', pinned)
  // 取消置顶，避免影响后续断言
  await page.evaluate(() => {
    const btn = document.querySelector('.ai-sessions .session .session-actions button')
    btn && btn.dispatchEvent(new MouseEvent('click', { bubbles: true }))
  })
  await page.waitForNetworkIdle({ timeout: 5000 }).catch(() => {})
  await sleep(1200)

  // 改名（第一条会话）
  await page.evaluate(() => document.querySelectorAll('.ai-sessions .session .session-actions button')[1]?.click())
  await page.waitForSelector('.el-message-box input', { timeout: 10000 })
  await page.evaluate(() => {
    const input = document.querySelector('.el-message-box input')
    input.value = ''
    input.dispatchEvent(new Event('input', { bubbles: true }))
  })
  await page.type('.el-message-box input', 'E2E 重命名')
  await page.evaluate(() => [...document.querySelectorAll('.el-message-box__btns button')].find((b) => b.textContent.includes('保存'))?.click())
  await sleep(1800)
  const renamed = await page.$eval('.ai-sessions .session-title', (e) => e.textContent.trim())
  check('会话改名生效', renamed === 'E2E 重命名', renamed)

  // 点击历史会话恢复
  await page.evaluate(() => document.querySelector('.ai-sessions .session')?.click())
  await sleep(1500)
  const restored = await page.evaluate(() => document.querySelectorAll('.message').length)
  check('点击历史会话恢复消息', restored >= 2, `消息数=${restored}`)

  // 新对话清空
  await page.evaluate(() => [...document.querySelectorAll('.header-right button')].find((b) => b.textContent.includes('新对话'))?.click())
  await sleep(600)
  const cleared = await page.evaluate(() => document.querySelectorAll('.message').length)
  check('新对话清空当前会话', cleared === 0, `消息数=${cleared}`)

  // 停止生成
  await page.type('.ai-input textarea', '统计所有用户、角色、菜单、公告的数量并逐个列出明细')
  await page.evaluate(() => [...document.querySelectorAll('.ai-input button')].find((b) => b.textContent.includes('发送'))?.click())
  await sleep(1800)
  await page.evaluate(() => [...document.querySelectorAll('.ai-input button')].find((b) => b.textContent.includes('停止'))?.click())
  await sleep(1500)
  const stopped = await page.evaluate(() => document.body.innerText.includes('已停止生成') || document.body.innerText.includes('请求失败'))
  check('停止生成生效', stopped)

  // 折叠面板 + 间隙
  await page.evaluate(() => [...document.querySelectorAll('.header-right button')].find((b) => b.textContent.includes('收起历史'))?.click())
  await sleep(700)
  const gap = await page.evaluate(() => {
    const aside = document.querySelector('.ai-sessions')
    const body = document.querySelector('.ai-body')
    if (!aside || !body) return -1
    return Math.round(body.getBoundingClientRect().left - aside.getBoundingClientRect().right)
  })
  check('折叠后无间隙', gap >= 0 && gap <= 1, `间隙=${gap}px`)

  // 删除会话（按唯一标题定位，避免列表刷新时序干扰）
  await sleep(1500)
  await page.evaluate(() => {
    const row = [...document.querySelectorAll('.ai-sessions .session')]
      .find((r) => r.querySelector('.session-title')?.textContent.trim() === 'E2E 重命名')
    const btns = row?.querySelectorAll('.session-actions button')
    btns && btns.length > 2 && btns[2].click()
  })
  await page.waitForSelector('.el-message-box', { timeout: 10000 })
  await page.evaluate(() => [...document.querySelectorAll('.el-message-box__btns button')].find((b) => b.textContent.includes('删除'))?.click())
  let gone = false
  for (let i = 0; i < 12 && !gone; i++) {
    await sleep(500)
    gone = await page.evaluate(() => ![...document.querySelectorAll('.ai-sessions .session-title')].some((t) => t.textContent.trim() === 'E2E 重命名'))
  }
  check('删除会话生效', gone)

  // 会话搜索（无匹配 → 0 条；清空 → 恢复）
  const beforeSearch = await page.$$eval('.ai-sessions .session', (els) => els.length)
  await page.evaluate(() => {
    const input = document.querySelector('.sessions-search input')
    input.value = '不存在的会话xyz'
    input.dispatchEvent(new Event('input', { bubbles: true }))
  })
  await sleep(1500)
  const zeroMatch = await page.$$eval('.ai-sessions .session', (els) => els.length)
  await page.evaluate(() => {
    const input = document.querySelector('.sessions-search input')
    input.value = ''
    input.dispatchEvent(new Event('input', { bubbles: true }))
  })
  await sleep(1500)
  const restoredSearch = await page.$$eval('.ai-sessions .session', (els) => els.length)
  check('会话搜索生效', zeroMatch === 0 && restoredSearch >= beforeSearch, `${beforeSearch} -> ${zeroMatch} -> ${restoredSearch}`)

  // ============ 3. 权限 ============
  const adminToken = await page.evaluate(() => localStorage.getItem('token') || sessionStorage.getItem('token'))
  const createUser = await fetch(BASE + '/api/user', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + adminToken },
    body: JSON.stringify({ code: 'NOPERM01', username: 'noperm01', nickname: '无权限用户', password: '123456', isAdmin: false })
  })
  check('创建无权限测试用户', createUser.status === 200 || createUser.status === 400, `status=${createUser.status}`)

  const page2 = await browser.newPage()
  await page2.setViewport({ width: 1440, height: 900 })
  await login(page2, 'noperm01')
  const menuText = await page2.evaluate(() => document.querySelector('.sidebar, aside')?.innerText || document.body.innerText)
  check('无权限用户看不到 AI 运维菜单', !menuText.includes('AI 运维'))

  await page2.goto(BASE + '/static/ai/AiOps', { waitUntil: 'networkidle2', timeout: 60000 })
  await sleep(1500)
  const denied = await page2.evaluate(() => document.body.innerText)
  check('直接访问被拦截（403/无权限）', /403|无权限|Forbidden/.test(denied), denied.replace(/\n/g, ' ').slice(0, 80))

  console.log('前端运行时错误数:', errors.length)
  errors.slice(0, 5).forEach((e) => console.log('  -', e))

  const failed = results.filter((r) => !r.ok)
  console.log('\n汇总: 通过', results.length - failed.length, '/', results.length,
    failed.length ? '失败项: ' + failed.map((f) => f.name).join(', ') : '')

  await browser.close()
  process.exit(failed.length ? 1 : 0)
}

main().catch((e) => { console.error('测试异常:', e.message); process.exit(1) })
