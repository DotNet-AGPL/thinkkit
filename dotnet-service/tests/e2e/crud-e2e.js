// 前端 CRUD 功能验收（真实接口，走页面表单）：公告管理 新增 → 编辑 → 删除
// 用法：BASE=http://127.0.0.1:5199 node crud-e2e.js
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

const title = 'E2E 公告 ' + Date.now().toString().slice(-6)
const title2 = title + '（改）'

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

  // 公告管理
  await page.goto(BASE + '/static/sys/NoticeManage', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('.el-table', { timeout: 30000 })
  await sleep(1200)

  // 新增
  await page.evaluate(() => {
    const btn = [...document.querySelectorAll('button')].find((b) => b.textContent.replace(/\s/g, '').includes('新增'))
    btn && btn.click()
  })
  await page.waitForSelector('.el-dialog', { timeout: 10000 })
  await sleep(500)
  await page.type('.el-dialog input[placeholder="请输入标题"]', title)
  await page.type('.el-dialog textarea[placeholder="请输入正文"]', '这是 E2E 自动创建的内容')
  await page.evaluate(() => {
    const btn = [...document.querySelectorAll('.el-dialog__footer button')].find((b) => b.textContent.trim() === '确定')
    btn && btn.click()
  })

  let created = false
  for (let i = 0; i < 20 && !created; i++) {
    await sleep(400)
    created = await page.evaluate((t) => document.body.innerText.includes(t), title)
  }
  check('新增公告后列表出现该行', created, title)

  // 查询过滤
  await page.type('input[placeholder="请输入标题搜索"]', title)
  await page.keyboard.press('Enter')
  await sleep(1200)
  const filteredRows = await page.$$eval('.el-table__body tbody tr', (els) => els.length)
  check('按标题搜索命中 1 条', filteredRows === 1, `行数=${filteredRows}`)

  // 编辑
  await page.evaluate(() => {
    const btn = [...document.querySelectorAll('.el-table__body tbody tr button')].find((b) => b.textContent.includes('编辑'))
    btn && btn.click()
  })
  await page.waitForSelector('.el-dialog', { timeout: 10000 })
  await sleep(800)
  const prefilled = await page.$eval('.el-dialog input[placeholder="请输入标题"]', (el) => el.value)
  check('编辑弹窗回填标题', prefilled === title, prefilled)

  await page.evaluate(() => {
    const input = document.querySelector('.el-dialog input[placeholder="请输入标题"]')
    input.value = ''
    input.dispatchEvent(new Event('input', { bubbles: true }))
  })
  await page.type('.el-dialog input[placeholder="请输入标题"]', title2)
  await page.evaluate(() => {
    const btn = [...document.querySelectorAll('.el-dialog__footer button')].find((b) => b.textContent.trim() === '确定')
    btn && btn.click()
  })

  let edited = false
  for (let i = 0; i < 20 && !edited; i++) {
    await sleep(400)
    edited = await page.evaluate((t) => document.body.innerText.includes(t), title2)
  }
  check('编辑后标题已更新', edited, title2)

  // 删除（确认框）
  await page.evaluate(() => {
    const btn = [...document.querySelectorAll('.el-table__body tbody tr button')].find((b) => b.textContent.includes('删除'))
    btn && btn.click()
  })
  await page.waitForSelector('.el-message-box', { timeout: 10000 })
  await sleep(400)
  const confirmBox = await page.evaluate(() => {
    const box = document.querySelector('.el-message-box')
    return box ? box.innerText.replace(/\s+/g, ' ') : ''
  })
  check('删除确认框为中文', /确定删除该公告/.test(confirmBox) && /确定/.test(confirmBox), confirmBox.slice(0, 40))
  await page.evaluate(() => {
    document.querySelector('.el-message-box__btns .el-button--primary')?.click()
  })

  let removed = false
  for (let i = 0; i < 20 && !removed; i++) {
    await sleep(400)
    removed = await page.evaluate((t) => !document.body.innerText.includes(t), title2)
  }
  check('删除后列表不再出现该行', removed)

  check('前端运行时无 JS 错误', errors.length === 0, errors.slice(0, 2).join(' | '))

  await browser.close()
  console.log(`\n前端 CRUD 验收: ${pass}/${pass + fail}`)
  process.exit(fail === 0 ? 0 : 1)
}

main().catch((e) => {
  console.error('测试异常:', e.message)
  process.exit(1)
})
