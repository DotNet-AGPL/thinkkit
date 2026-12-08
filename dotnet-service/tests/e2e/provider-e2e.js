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

  // 登录
  await page.goto(BASE + '/static/', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForSelector('input[placeholder="请输入用户名"]', { timeout: 20000 })
  await page.type('input[placeholder="请输入用户名"]', 'admin')
  await page.type('input[placeholder="请输入密码"]', '123456')
  await page.evaluate(() => [...document.querySelectorAll('button')].find((b) => b.textContent.replace(/\s/g, '').includes('登录'))?.click())
  await page.waitForFunction(() => !document.querySelector('input[placeholder="请输入用户名"]'), { timeout: 30000 })

  // 侧边栏：展开「智能中心」应看到「AI 模型配置」
  await page.waitForFunction(() => document.body.innerText.includes('智能中心'), { timeout: 20000 })
  await page.evaluate(() => {
    const item = [...document.querySelectorAll('.el-sub-menu__title')].find((el) => el.textContent.includes('智能中心'))
    item && item.dispatchEvent(new MouseEvent('click', { bubbles: true }))
  })
  let menuOk = false
  for (let i = 0; i < 10 && !menuOk; i++) {
    await sleep(400)
    menuOk = await page.evaluate(() => document.body.innerText.includes('AI 模型配置'))
  }
  check('侧边栏出现 AI 模型配置', menuOk)

  // 进入页面
  await page.goto(BASE + '/static/ai/AiProvider', { waitUntil: 'networkidle2', timeout: 60000 })
  await page.waitForFunction(() => document.body.innerText.includes('模型通道'), { timeout: 30000 })
  await sleep(1500)

  const rowCount = await page.$$eval('.provider-table .el-table__body tbody tr', (els) => els.length)
  check('通道列表有数据', rowCount >= 1, `行数=${rowCount}`)

  const columns = await page.$$eval('.provider-table .el-table__header th', (els) =>
    els.map((e) => e.innerText.trim()).filter(Boolean)
  )
  check(
    '列表列齐全',
    ['名称', '会话头', '模型', 'Key', '并发', '命中', '状态', '操作'].every((c) => columns.includes(c)),
    columns.join('/')
  )

  // 编辑弹窗（验证回填）
  await page.evaluate(() => {
    const btn = [...document.querySelectorAll('.provider-table .el-table__body tbody tr button')].find((b) => b.textContent.includes('编辑'))
    btn && btn.click()
  })
  await page.waitForSelector('.provider-form', { timeout: 10000 })
  await sleep(600)
  const filled = await page.evaluate(() => {
    const read = (label) => {
      const item = [...document.querySelectorAll('.provider-form .el-form-item')].find((el) =>
        (el.querySelector('.el-form-item__label')?.textContent || '').trim().startsWith(label)
      )
      return item?.querySelector('input')?.value || ''
    }
    return { apiKey: read('API Key'), model: read('模型'), headers: read('会话头') }
  })
  check(
    '编辑弹窗回填模型与 Key',
    filled.model.length > 0 && filled.apiKey.length > 0,
    `model=${filled.model} 会话头=${filled.headers || '—'}`
  )
  await page.evaluate(() => document.querySelector('.el-dialog__headerbtn')?.click())
  await sleep(600)

  // 可选：验证「改 Key 立即生效」（默认关闭，避免异常中断时把通道留成坏 Key）
  if (process.env.E2E_KEY_EDIT === '1') {
    const openEdit = async () => {
      await page.evaluate(() => {
        const btn = [...document.querySelectorAll('.provider-table .el-table__body tbody tr button')].find((b) => b.textContent.includes('编辑'))
        btn && btn.click()
      })
      await page.waitForSelector('.provider-form', { timeout: 10000 })
      await sleep(500)
    }

    const readKey = async () => {
      await openEdit()
      const value = await page.evaluate(() => {
        const item = [...document.querySelectorAll('.provider-form .el-form-item')].find((el) =>
          (el.querySelector('.el-form-item__label')?.textContent || '').trim().startsWith('API Key')
        )
        return item?.querySelector('input')?.value || ''
      })
      await page.evaluate(() => document.querySelector('.el-dialog__headerbtn')?.click())
      await sleep(400)
      return value
    }

    const writeKey = async (value) => {
      await openEdit()
      await page.evaluate((v) => {
        const item = [...document.querySelectorAll('.provider-form .el-form-item')].find((el) =>
          (el.querySelector('.el-form-item__label')?.textContent || '').trim().startsWith('API Key')
        )
        const input = item?.querySelector('input')
        if (!input) return
        input.value = v
        input.dispatchEvent(new Event('input', { bubbles: true }))
        input.dispatchEvent(new Event('change', { bubbles: true }))
      }, value)
      await sleep(300)
      await page.evaluate(() => [...document.querySelectorAll('.el-dialog__footer button')].find((b) => b.textContent.includes('保存'))?.click())
      await sleep(2200)
    }

    const goodKey = await readKey()
    check('读到当前 Key', goodKey.length > 10, goodKey.slice(0, 10) + '…')

    try {
      await writeKey('oc_sk_invalid_for_e2e')

      await page.goto(BASE + '/static/ai/AiAssistant', { waitUntil: 'networkidle2', timeout: 60000 })
      await page.waitForFunction(() => document.body.innerText.includes('智能助手'), { timeout: 30000 })
      await sleep(1000)
      await page.type('textarea[placeholder^="输入问题"]', '现在有哪些会议？')
      await page.keyboard.down('Enter')
      await page.keyboard.up('Enter')

      let failedText = ''
      for (let i = 0; i < 45 && !failedText; i++) {
        await sleep(1000)
        failedText = await page.evaluate(() => {
          const text = document.body.innerText
          const match = text.match(/请求失败[^\n]*/)
          return match ? match[0] : text.includes('AI 服务暂时不可用') ? '已失败' : ''
        })
      }
      check('坏 Key 提问失败（说明新 Key 已生效）', failedText.length > 0, failedText.slice(0, 50))

      await page.goto(BASE + '/static/ai/AiProvider', { waitUntil: 'networkidle2', timeout: 60000 })
      await page.waitForFunction(() => document.body.innerText.includes('模型通道'), { timeout: 30000 })
      await sleep(1500)
      const badRow = await page.$eval('.provider-table .el-table__body tbody tr', (el) => el.innerText.replace(/\s+/g, ' '))
      check('坏 Key 后状态为失效/冷却', /凭据失效|冷却中/.test(badRow), badRow.slice(0, 80))
    } finally {
      await writeKey(goodKey)
    }

    await page.goto(BASE + '/static/ai/AiProvider', { waitUntil: 'networkidle2', timeout: 60000 })
    await page.waitForFunction(() => document.body.innerText.includes('模型通道'), { timeout: 30000 })
    await sleep(1500)
    const restoredRow = await page.$eval('.provider-table .el-table__body tbody tr', (el) => el.innerText.replace(/\s+/g, ' '))
    check('恢复 Key 后不残留失效状态', !/凭据失效|冷却中/.test(restoredRow), restoredRow.slice(0, 80))
  }

  // 连通性测试（会真实请求一次模型）
  await page.evaluate(() => {
    const btn = [...document.querySelectorAll('.provider-table .el-table__body tbody tr button')].find((b) => b.textContent.includes('测试'))
    btn && btn.click()
  })
  let testMessage = ''
  for (let i = 0; i < 120 && !testMessage.includes('连通'); i++) {
    await sleep(500)
    testMessage = await page.evaluate(() => document.querySelector('.el-message')?.innerText.trim() || '')
  }
  check('连通性测试返回结果', testMessage.includes('连通'), testMessage.slice(0, 60))

  // 启停（停用再启用，净变化为零）
  const toggleLabel = await page.evaluate(() => {
    const row = document.querySelector('.provider-table .el-table__body tbody tr')
    const btn = [...row.querySelectorAll('button')].find((b) => b.textContent.includes('启用') || b.textContent.includes('停用'))
    return btn?.textContent.trim() || ''
  })
  await page.evaluate(() => {
    const row = document.querySelector('.provider-table .el-table__body tbody tr')
    const btn = [...row.querySelectorAll('button')].find((b) => b.textContent.includes('启用') || b.textContent.includes('停用'))
    btn && btn.click()
  })
  await sleep(2000)
  const flipped = await page.evaluate(() => {
    const row = document.querySelector('.provider-table .el-table__body tbody tr')
    const btn = [...row.querySelectorAll('button')].find((b) => b.textContent.includes('启用') || b.textContent.includes('停用'))
    return btn?.textContent.trim() || ''
  })
  check('启停切换生效', toggleLabel !== flipped && flipped !== '', `${toggleLabel} -> ${flipped}`)

  // 复原
  await page.evaluate(() => {
    const row = document.querySelector('.provider-table .el-table__body tbody tr')
    const btn = [...row.querySelectorAll('button')].find((b) => b.textContent.includes('启用') || b.textContent.includes('停用'))
    btn && btn.click()
  })
  await sleep(2000)

  // 刷新缓存
  await page.evaluate(() => {
    const btn = [...document.querySelectorAll('.header-right button')].find((b) => b.textContent.includes('刷新缓存'))
    btn && btn.click()
  })
  await sleep(2000)
  const cacheMessage = await page.evaluate(() => document.querySelector('.el-message')?.innerText.trim() || '')
  check('手动刷新缓存', cacheMessage.includes('缓存已刷新'), cacheMessage)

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
