#requires -Version 5.1
<#
    看用户反馈 —— HAUEJW

    用法（仓库根目录下）：
        .\tools\feedback.ps1              看最近 20 条（默认）
        .\tools\feedback.ps1 -Limit 50    看最近 50 条
        .\tools\feedback.ps1 -All         看全部（最多 500 条）
        .\tools\feedback.ps1 -Stats       只看总数与今日数

    依赖：ssh（Windows 自带），以及先把免密配好：
        .\tools\notice.ps1 setup-key
#>
param(
    [int]$Limit = 20,
    [switch]$All,
    [switch]$Stats,
    # 自检用：直接喂一段 JSON，跳过 ssh
    [string]$Json = ''
)

$ErrorActionPreference = 'Stop'

$script:ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
if (-not $script:ScriptDir) { $script:ScriptDir = (Get-Location).Path }
$script:CfgPath = Join-Path $script:ScriptDir 'publish.json'
$script:Defaults = [ordered]@{ user = 'root'; host = 'YOUR_VPS_HOST'; port = 22 }

function Get-Config {
    if (-not (Test-Path -LiteralPath $script:CfgPath)) { return $script:Defaults }
    $raw = [IO.File]::ReadAllText($script:CfgPath, [Text.Encoding]::UTF8) | ConvertFrom-Json
    $out = [ordered]@{}
    foreach ($k in $script:Defaults.Keys) {
        $v = $raw.$k
        if ($null -ne $v -and "$v" -ne '') { $out[$k] = $v } else { $out[$k] = $script:Defaults[$k] }
    }
    return $out
}

$script:Cfg = Get-Config
if (-not $script:Cfg.host -or $script:Cfg.host -eq 'YOUR_VPS_HOST') {
    Write-Host "还没配置服务器地址。" -ForegroundColor Yellow
    Write-Host "在本文件同目录建一个 publish.json，写上一行：" -ForegroundColor DarkGray
    Write-Host '  { "user": "root", "host": "你的服务器IP或域名", "port": 22 }' -ForegroundColor Cyan
    Write-Host "（publish.json 已在 .gitignore 里，不会被提交）" -ForegroundColor DarkGray
    exit 1
}
$script:Target = "$($script:Cfg.user)@$($script:Cfg.host)"
$script:Query = Join-Path $script:ScriptDir 'feedback_query.py'

if (-not (Test-Path -LiteralPath $script:Query)) {
    Write-Host "缺少 feedback_query.py" -ForegroundColor Red
    exit 1
}

$want = if ($All) { 500 } else { [Math]::Max(1, $Limit) }
Write-Host "· 从 $($script:Target) 读取反馈（最近 $want 条）" -ForegroundColor DarkGray

# 把查询脚本从标准输入喂给服务器上的 python3：
# 这样不用管引号转义，输出又是纯 ASCII JSON，中文不会在路上被改成乱码。
if ($Json) {
    $raw = @($Json)
} else {
    $py = [IO.File]::ReadAllText($script:Query, [Text.Encoding]::UTF8)
    $raw = $py | & ssh.exe -p "$($script:Cfg.port)" -o BatchMode=yes -o ConnectTimeout=15 $script:Target "python3 - $want"
}
if (-not $Json -and $LASTEXITCODE -ne 0) {
    Write-Host "✗ ssh 失败（exit $LASTEXITCODE）。可能是还没配免密：" -ForegroundColor Red
    Write-Host "   .\tools\notice.ps1 setup-key" -ForegroundColor Yellow
    exit 1
}

$data = $null
try {
    $data = ($raw -join "`n") | ConvertFrom-Json
} catch {
    Write-Host "✗ 服务器返回的不是预期 JSON：" -ForegroundColor Red
    $raw | Select-Object -First 8 | ForEach-Object { Write-Host "   $_" -ForegroundColor DarkGray }
    exit 1
}

if ($data.error) {
    Write-Host "✗ 读取数据库失败：$($data.error)" -ForegroundColor Red
    Write-Host "   数据库路径 $($data.db)，检查系统服务是否用了别的 HAUEJW_DB" -ForegroundColor DarkGray
    exit 1
}

Write-Host ("共 {0} 条，今天 {1} 条" -f $data.total, $data.today) -ForegroundColor White

if ($Stats) { exit 0 }

$rows = @($data.rows)
if ($rows.Count -eq 0) {
    Write-Host "还没有人反馈。" -ForegroundColor Yellow
    exit 0
}

Write-Host ''
$kindName = @{ bug = '问题'; idea = '建议'; other = '其它' }
$i = 0
foreach ($r in $rows) {
    $i++
    $k = $kindName[$r.kind]
    if (-not $k) { $k = $r.kind }
    Write-Host ("[{0}] {1}  #{2}" -f $k, $r.created_at, $r.id) -ForegroundColor Cyan
    Write-Host ("   {0}" -f $r.body)
    $meta = @()
    if ($r.contact) { $meta += "联系：$($r.contact)" }
    if ($r.version_name) { $meta += "$($r.version_name) ($($r.version_code))" }
    if ($r.device) { $meta += $r.device }
    if ($meta.Count -gt 0) {
        Write-Host ("   " + ($meta -join ' · ')) -ForegroundColor DarkGray
    }
    if ($i -lt $rows.Count) { Write-Host '' }
}
