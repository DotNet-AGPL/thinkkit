// 颜色防回归校验：禁止在业务代码中使用 hex 字面量（令牌目录 src/styles 除外）
// 用法：npm run lint:colors
import { readdirSync, readFileSync, statSync } from 'node:fs'
import { join, extname, relative } from 'node:path'

const SRC = join(process.cwd(), 'src')
const ALLOW_DIR = join(SRC, 'styles')
const exts = new Set(['.vue', '.scss', '.ts'])
const HEX = /#[0-9a-fA-F]{3,8}\b/g

function walk(dir, out = []) {
  for (const name of readdirSync(dir)) {
    const p = join(dir, name)
    const st = statSync(p)
    if (st.isDirectory()) walk(p, out)
    else if (exts.has(extname(p))) out.push(p)
  }
  return out
}

const hits = []
for (const file of walk(SRC)) {
  if (file.startsWith(ALLOW_DIR)) continue
  const lines = readFileSync(file, 'utf8').split(/\r?\n/)
  lines.forEach((line, i) => {
    if (line.includes('color-ok')) return // 允许通过 color-ok 标记豁免（如打印窗口独立 HTML/Canvas）
    const m = line.match(HEX)
    if (m) hits.push(`${relative(process.cwd(), file)}:${i + 1}: ${m.join(', ')}`)
  })
}

if (hits.length) {
  console.error(`发现 ${hits.length} 处硬编码颜色（应使用 var(--el-*) / var(--app-*)）：`)
  hits.forEach((h) => console.error('  ' + h))
  process.exit(1)
}
console.log('颜色检查通过：未发现硬编码 hex。')
