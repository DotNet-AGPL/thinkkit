# mysql-connector 依赖安装脚本
# 在 Skill 目录内本地安装，避免全局污染

$scriptRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $scriptRoot

Write-Host "检查 Node.js 环境..." -ForegroundColor Cyan
try {
    $nodeVersion = node -v
    Write-Host "Node.js 已安装: $nodeVersion" -ForegroundColor Green
} catch {
    Write-Error "未检测到 Node.js。请先从 https://nodejs.org 下载并安装。"
    exit 1
}

Write-Host "`n正在本地安装 mysql2 库 (安装到当前目录 node_modules)..." -ForegroundColor Cyan
npm install

if ($LASTEXITCODE -eq 0) {
    Write-Host "`n✓ 依赖安装成功！mysql2 已安装在: $scriptRoot\node_modules" -ForegroundColor Green
    Write-Host "可通过 node 脚本直接调用 MySQL 连接功能。" -ForegroundColor Cyan
} else {
    Write-Error "`n安装失败，请检查网络连接或 npm 配置。"
    exit 1
}
