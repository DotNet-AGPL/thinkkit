const { spawnSync } = require('child_process')

const scripts = ['smoke.js', 'crud-e2e.js', 'provider-e2e.js', 'ai-e2e.js', 'memory-e2e.js', 'session-e2e.js', 'time-sweep.js']
const failed = []

for (const script of scripts) {
  console.log(`\n===== ${script} =====`)
  const result = spawnSync(process.execPath, [script], { stdio: 'inherit' })
  if (result.status !== 0) failed.push(script)
}

console.log(`\n===== 汇总 =====`)
console.log(failed.length === 0 ? '全部通过' : `失败: ${failed.join(', ')}`)
process.exit(failed.length === 0 ? 0 : 1)
