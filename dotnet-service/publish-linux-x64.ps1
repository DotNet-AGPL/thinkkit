<#
.SYNOPSIS
    ThinkKit 服务端发布（linux-x64 自包含）-> deploy-out\<yyyyMMdd-HHmmss>\

.DESCRIPTION
    产物结构：
      deploy-out\<stamp>\WebApi-linux\             服务端（self-contained）
      deploy-out\<stamp>\thinkkit-linux-x64.tar.gz  上传用压缩包

    发布前强制跑测试（含启动期审计：端点访问规则 / AI 工具面），失败即中止。

.PARAMETER SkipTest
    跳过测试门禁（仅排障用，正常发布不要加）

.PARAMETER StockGC
    使用 stock GC 发布（-p:UseSatoriGC=false），默认保留 SatoriGC

.EXAMPLE
    .\publish-linux-x64.ps1
    .\publish-linux-x64.ps1 -SkipTest
    .\publish-linux-x64.ps1 -StockGC
#>
param(
    [switch]$SkipTest,
    [switch]$StockGC
)

$ErrorActionPreference = 'Stop'

# 关闭 MSBuild 节点复用：避免常驻节点跨进程持有 bin 下 DLL 句柄，
# 导致下一次 dotnet publish 报 MSB4018「file is being used by another process」
$env:MSBUILDDISABLENODEREUSE = '1'

$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$Stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$Out = Join-Path $Root "deploy-out\$Stamp"
$ServerOut = Join-Path $Out 'WebApi-linux'
$ServerProj = Join-Path $Root 'src\Presentation\WebApi\WebApi.csproj'
$Solution = Join-Path $Root 'ThinkKit.slnx'

# ===== 测试门禁 =====
# 启动期审计（端点访问规则 fail-closed、AI 工具面只读）已下沉到 tests/IntegrationTest，
# 这里作为发布门禁强制执行：测试不过就不打包。
if (-not $SkipTest) {
    Write-Host '[0/4] 运行测试（含启动期审计）'

    & dotnet test $Solution -c Debug --nologo
    $testOk = ($LASTEXITCODE -eq 0)

    if (-not $testOk) {
        # 某些机器（如本机 360 安全卫士会拦截 vcruntime140/msvcp140*.dll 写入仓库目录）
        # 会导致解决方案级构建失败。退化为"分项目 + 测试产物输出到临时目录"再试一次。
        Write-Warning '解决方案级测试失败，尝试分项目执行（产物输出到临时目录）'
        $TmpOut = Join-Path $env:TEMP "thinkkit-test-$Stamp"

        & dotnet test (Join-Path $Root 'tests\UnitTest\UnitTest.csproj') -c Debug --nologo
        $unitOk = ($LASTEXITCODE -eq 0)

        & dotnet test (Join-Path $Root 'tests\IntegrationTest\IntegrationTest.csproj') -c Debug --nologo -p:OutputPath="$TmpOut\"
        $itOk = ($LASTEXITCODE -eq 0)

        $testOk = ($unitOk -and $itOk)
    }

    if (-not $testOk) {
        throw "测试失败，已终止发布（如确需跳过，添加 -SkipTest）"
    }
}

Write-Host "[1/4] 准备目录 $Out"
New-Item -ItemType Directory -Path $ServerOut -Force | Out-Null

Write-Host '[2/4] 发布服务端 (linux-x64, self-contained)'
$gcArg = if ($StockGC) { '-p:UseSatoriGC=false' } else { '' }
$publishArgs = @(
    'publish', $ServerProj,
    '-c', 'Release',
    '-r', 'linux-x64',
    '--self-contained', 'true',
    '-p:PublishSingleFile=false',
    '-p:PublishTrimmed=false',
    '-o', $ServerOut,
    '--nologo'
)
if ($gcArg) { $publishArgs += $gcArg }
& dotnet @publishArgs
if ($LASTEXITCODE -ne 0) { throw "dotnet publish 失败，退出码 $LASTEXITCODE" }

Write-Host '[3/4] 打包'
$Tar = Join-Path $Out 'thinkkit-linux-x64.tar.gz'
tar -czf $Tar -C $ServerOut .
if ($LASTEXITCODE -ne 0) { throw "打包失败，退出码 $LASTEXITCODE" }

$sizeMb = [Math]::Round((Get-Item $Tar).Length / 1MB, 1)
Write-Host ''
Write-Host "[4/4] 发布完成：$Out"
Write-Host "  服务端：$ServerOut"
Write-Host "  压缩包：$Tar（$sizeMb MB）"
if ($StockGC) { Write-Host '  GC：stock .NET' } else { Write-Host '  GC：Satori' }
