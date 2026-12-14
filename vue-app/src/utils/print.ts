/**
 * 同页打印工具
 *
 * 用法：把要打印的内容拼成 HTML，交给 printHtml()。
 * - 在当前页面插入只用于打印的容器：屏幕隐藏，打印时显示；
 * - 打印时隐藏 body 下其它节点（含 Element Plus 传送到 body 的弹窗）；
 * - 等内容里的图片加载完再唤起 window.print()；
 * - 打印对话框关闭（打印或取消）后自动清理，60s 兜底防残留；
 * - 正在打印时忽略重复调用。
 *
 * 注意：不要用 window.open / iframe 另起文档打印——独立打印上下文会让部分
 * 证卡打印机驱动的「用户配置」窗口弹出来，同页打印已验证正常。
 */

export interface PrintOptions {
  /** 打印内容 HTML（调用方负责转义） */
  html: string
  /** @page 规则，如 'margin-left: 10mm; margin-top: 5mm'；默认四周 10mm */
  pageRule?: string
  /** 打印期间临时替换 document.title，打印后恢复 */
  title?: string
}

const ROOT_ID = 'app-print-root'
const STYLE_ID = 'app-print-style'
const CLEANUP_DELAY_MS = 60_000

let printing = false

/** HTML 转义（打印模板拼字符串用） */
export function escapeHtml(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

/** 等待容器内图片加载完成，超时也继续 */
function waitForImages(root: HTMLElement, timeoutMs = 3000): Promise<void> {
  const images = Array.from(root.querySelectorAll('img'))
  const pending = images.filter((img) => !img.complete)
  if (pending.length === 0) return Promise.resolve()

  return new Promise<void>((resolve) => {
    let remaining = pending.length
    let settled = false

    const finish = () => {
      if (settled) return
      settled = true
      clearTimeout(timer)
      resolve()
    }
    const timer = setTimeout(finish, timeoutMs)
    const done = () => {
      if (--remaining <= 0) finish()
    }

    pending.forEach((img) => {
      img.addEventListener('load', done, { once: true })
      img.addEventListener('error', done, { once: true })
    })
  })
}

/** 同页打印一段 HTML */
export function printHtml({ html, pageRule = 'margin: 10mm', title }: PrintOptions): void {
  if (printing || !html.trim()) return
  printing = true

  const root = document.createElement('div')
  root.id = ROOT_ID
  root.innerHTML = html
  document.body.appendChild(root)

  const style = document.createElement('style')
  style.id = STYLE_ID
  style.textContent = `
    #${ROOT_ID} { display: none; }
    @page { ${pageRule}; }
    @media print {
      html, body { margin: 0 !important; padding: 0 !important; background: #fff !important; }
      body > *:not(#${ROOT_ID}) { display: none !important; }
      #${ROOT_ID} { display: block !important; }
    }
  `
  document.head.appendChild(style)

  const prevTitle = document.title
  if (title) document.title = title

  let cleaned = false
  const cleanup = () => {
    if (cleaned) return
    cleaned = true
    printing = false
    root.remove()
    style.remove()
    document.title = prevTitle
    window.removeEventListener('afterprint', cleanup)
  }

  window.addEventListener('afterprint', cleanup)
  setTimeout(cleanup, CLEANUP_DELAY_MS)

  waitForImages(root).then(() => {
    requestAnimationFrame(() => window.print())
  })
}
