#requires -Version 5.1
<#
    公告发布工具 —— HAUEJW

    用法（仓库根目录下）：
        .\tools\notice.ps1                    交互式菜单
        .\tools\notice.ps1 list               看线上现有公告
        .\tools\notice.ps1 publish            交互式发布一条
        .\tools\notice.ps1 publish -Title "标题" -Body "正文" [-Action 链接] [-ActionText 按钮字] [-Days 30] [-Level info|warn]
        .\tools\notice.ps1 remove -Id notice-20261204-1930
        .\tools\notice.ps1 verify             只拉线上 JSON，确认真的生效
        .\tools\notice.ps1 setup-key          第一次用：配免密登录，只需输入一次密码

    依赖：Windows 自带的 OpenSSH（ssh.exe / scp.exe）+ PowerShell 5.1。
#>
param(
    [Parameter(Position = 0)]
    [ValidateSet('menu', 'list', 'publish', 'remove', 'verify', 'pull', 'setup-key')]
    [string]$Command = 'menu',

    [string]$Title = '',
    [string]$Body = '',
    [string]$Action = '',
    [string]$ActionText = '',
    [int]$Days = 0,
    [string]$Id = '',
    [ValidateSet('info', 'warn')]
    [string]$Level = 'info'
)

$ErrorActionPreference = 'Stop'

# ---------- 路径与配置（函数里一律用 $script: 前缀读） ----------
$script:ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
if (-not $script:ScriptDir) { $script:ScriptDir = (Get-Location).Path }
$script:CfgPath = Join-Path $script:ScriptDir 'publish.json'
$script:Defaults = [ordered]@{
    user       = 'root'
    host       = 'YOUR_VPS_HOST'
    port       = 22
    remoteDir  = '/srv/hauejw/site'
    remoteFile = 'notices.json'
    publicUrl  = 'https://hauejw.cxywh.cn/notices.json'
    siteUrl    = 'https://hauejw.cxywh.cn'
}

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
$script:RemotePath = "$($script:Cfg.remoteDir.TrimEnd('/'))/$($script:Cfg.remoteFile)"
$script:LocalFile = Join-Path $script:ScriptDir $script:Cfg.remoteFile
$script:HistoryDir = Join-Path $script:ScriptDir 'notices-history'

# ---------- 小工具 ----------
function Say-Step($t) { Write-Host "· $t" -ForegroundColor DarkGray }
function Say-Ok($t) { Write-Host "✓ $t" -ForegroundColor Green }
function Say-Warn($t) { Write-Host "! $t" -ForegroundColor Yellow }
function Say-Err($t) { Write-Host "✗ $t" -ForegroundColor Red }

function Read-JsonFile($path) {
    if (-not (Test-Path -LiteralPath $path)) { return [pscustomobject]@{ version = 1; items = @() } }
    $txt = [IO.File]::ReadAllText($path, [Text.Encoding]::UTF8)
    if (-not $txt.Trim()) { return [pscustomobject]@{ version = 1; items = @() } }
    return ($txt | ConvertFrom-Json)
}

function Write-JsonFile($obj, $path) {
    $json = $obj | ConvertTo-Json -Depth 8
    [IO.File]::WriteAllText($path, $json, (New-Object Text.UTF8Encoding($false)))
}

function Get-LiveJson {
    Say-Step "读取线上 $($script:Cfg.publicUrl)"
    $r = Invoke-WebRequest -Uri $script:Cfg.publicUrl -UseBasicParsing -TimeoutSec 20
    # 响应头里没有 charset，PowerShell 会按 ISO-8859-1 解，中文变乱码；
    # 所以直接拿原始字节按 UTF-8 解一次。
    $bytes = $r.RawContentStream.ToArray()
    $txt = [Text.Encoding]::UTF8.GetString($bytes)
    return ($txt | ConvertFrom-Json)
}

function Get-LiveJsonSafe {
    try { return (Get-LiveJson) } catch { Say-Warn "线上取不到：$($_.Exception.Message)"; return $null }
}

function Send-Upload($localPath) {
    Say-Step "上传 -> $($script:Target):$($script:RemotePath)"
    $p = @(
        '-q'
        '-P', "$($script:Cfg.port)"
        '-o', 'StrictHostKeyChecking=accept-new'
        '-o', 'ConnectTimeout=15'
        $localPath
        "$($script:Target):$($script:RemotePath)"
    )
    & scp.exe @p
    if ($LASTEXITCODE -ne 0) {
        Say-Err "上传失败（exit $LASTEXITCODE）。若提示 Permission denied，先跑：.\tools\notice.ps1 setup-key"
        throw 'upload failed'
    }
    Say-Ok '上传完成'
}

function Save-History($obj, $tag) {
    if (-not (Test-Path -LiteralPath $script:HistoryDir)) {
        New-Item -ItemType Directory -Path $script:HistoryDir | Out-Null
    }
    $f = Join-Path $script:HistoryDir ("{0}-{1}.json" -f (Get-Date -Format 'yyyyMMdd-HHmmss'), $tag)
    Write-JsonFile $obj $f
    Say-Step "本地留档：$f"
}

function Show-Item($it, [int]$n) {
    $until = if ($it.until) { "至 $($it.until)" } else { '长期有效' }
    $link = if ($it.action) { "  按钮：$($it.actionText) -> $($it.action)" } else { '' }
    Write-Host ("  {0}. [{1}] {2}" -f $n, $it.id, $it.title) -ForegroundColor Cyan
    Write-Host ("     {0}" -f $it.body)
    Write-Host ("     $($it.date) · $until$link") -ForegroundColor DarkGray
}

# ---------- 命令 ----------
function Invoke-List {
    $j = Get-LiveJsonSafe
    if (-not $j) { $j = Read-JsonFile $script:LocalFile }
    $items = @($j.items)
    if ($items.Count -eq 0) { Say-Warn '没有任何公告'; return }
    Write-Host ''
    Write-Host "共 $($items.Count) 条公告：" -ForegroundColor White
    $n = 1
    foreach ($it in $items) { Show-Item $it $n; $n++ }
    Write-Host ''
}

function Invoke-Publish {
    if (-not $Title) { $Title = (Read-Host '标题（一句话，别超过 30 字）').Trim() }
    if (-not $Title) { Say-Err '标题不能为空'; return }
    if (-not $Body) { $Body = (Read-Host '正文（一两句话说清）').Trim() }
    if (-not $Body) { Say-Err '正文不能为空'; return }

    if (-not $Action) {
        $a = (Read-Host '要加一个按钮吗？有就填链接（https://...），没有直接回车').Trim()
        if ($a) { $Action = $a }
    }
    if ($Action -and $Action -notmatch '^https?://') {
        Say-Warn "「$Action」不像链接，忽略按钮（公告只发文字）"
        $Action = ''
        $ActionText = ''
    }
    if ($Action -and -not $ActionText) {
        $ActionText = (Read-Host '按钮文字（直接回车 = 查看详情）').Trim()
        if (-not $ActionText) { $ActionText = '查看详情' }
    }
    if ($Days -le 0) {
        $d = (Read-Host '几天后自动下线？（直接回车 = 长期）').Trim()
        if ($d -match '^\d+$') { $Days = [int]$d }
    }

    $now = Get-Date
    $item = [ordered]@{
        id    = 'notice-' + $now.ToString('yyyyMMdd-HHmm')
        date  = $now.ToString('yyyy-MM-dd')
        title = $Title
        body  = $Body
        level = $Level
    }
    if ($Action) { $item.action = $Action; $item.actionText = $ActionText }
    if ($Days -gt 0) { $item.until = $now.AddDays($Days).ToString('yyyy-MM-dd') }

    $live = Get-LiveJsonSafe
    if (-not $live) { $live = Read-JsonFile $script:LocalFile }
    $today = $now.ToString('yyyy-MM-dd')
    $keep = New-Object System.Collections.ArrayList
    foreach ($old in @($live.items)) {
        if ($old.id -eq $item.id) { continue }
        if ($old.until -and "$($old.until)" -lt $today) { Say-Step "跳过已过期：$($old.title)"; continue }
        [void]$keep.Add($old)
    }
    $out = [ordered]@{ version = 1; items = @($item) + @($keep) }

    Write-Host ''
    Write-Host '即将发布：' -ForegroundColor White
    Show-Item ([pscustomobject]$item) 1
    Write-Host ''
    $ok = Read-Host '确认发布？(y/N)'
    if ($ok -notmatch '^[yY]') { Say-Warn '已取消'; return }

    Write-JsonFile $out $script:LocalFile
    Save-History $out 'publish'
    Send-Upload $script:LocalFile

    Start-Sleep -Seconds 1
    $check = Get-LiveJsonSafe
    if ($check -and (@($check.items) | Where-Object { $_.id -eq $item.id })) {
        Say-Ok "已生效，线上能看到「$($item.title)」"
        Say-Step '客户端：重开应用，或进「我的 → 关于」即可看到'
    } else {
        Say-Warn '上传成功，但线上暂未读到，等 10 秒执行 verify 再看'
    }
}

function Invoke-Remove {
    if (-not $Id) { $Id = (Read-Host '要删除的公告 id（先跑 list 看 id）').Trim() }
    if (-not $Id) { return }
    $live = Get-LiveJsonSafe
    if (-not $live) { $live = Read-JsonFile $script:LocalFile }
    $items = @($live.items)
    $hit = $items | Where-Object { $_.id -eq $Id }
    if (-not $hit) { Say-Err "没有 id 为 $Id 的公告"; return }
    Write-Host "将删除：$($hit.title)" -ForegroundColor Yellow
    $ok = Read-Host '确认删除？(y/N)'
    if ($ok -notmatch '^[yY]') { Say-Warn '已取消'; return }

    $rest = New-Object System.Collections.ArrayList
    foreach ($it in $items) { if ($it.id -ne $Id) { [void]$rest.Add($it) } }
    $out = [ordered]@{ version = 1; items = @($rest) }
    Write-JsonFile $out $script:LocalFile
    Save-History $out "remove-$Id"
    Send-Upload $script:LocalFile
    Start-Sleep -Seconds 1
    $check = Get-LiveJsonSafe
    if ($check -and -not (@($check.items) | Where-Object { $_.id -eq $Id })) { Say-Ok '已删除' }
    else { Say-Warn '已上传，线上稍后再确认' }
}

function Invoke-Verify {
    $j = Get-LiveJsonSafe
    if (-not $j) { return }
    $items = @($j.items)
    Say-Ok "线上 $($items.Count) 条公告"
    $n = 1
    foreach ($it in $items) { Show-Item $it $n; $n++ }
}

function Invoke-Pull {
    $j = Get-LiveJson
    Write-JsonFile $j $script:LocalFile
    Say-Ok "已保存到 $($script:LocalFile)"
}

function Invoke-SetupKey {
    $key = Join-Path $env:USERPROFILE '.ssh\id_ed25519'
    if (-not (Test-Path -LiteralPath $key)) {
        New-Item -ItemType Directory -Force -Path (Split-Path -Parent $key) | Out-Null
        Say-Step "生成密钥 $key"
        & ssh-keygen.exe -t ed25519 -N '""' -C 'hauejw-notice' -f $key
        if ($LASTEXITCODE -ne 0) { Say-Err 'ssh-keygen 失败'; return }
    } else {
        Say-Step "已有密钥 $key"
    }
    $pub = ([IO.File]::ReadAllText("$key.pub")).Trim()
    Write-Host ''
    Write-Host '接下来会问一次服务器密码（这是最后一次）。' -ForegroundColor White
    Write-Host ''
    & ssh.exe -p "$($script:Cfg.port)" -o StrictHostKeyChecking=accept-new $script:Target "mkdir -p ~/.ssh && chmod 700 ~/.ssh && printf '%s\n' '$pub' >> ~/.ssh/authorized_keys && chmod 600 ~/.ssh/authorized_keys && echo KEY_INSTALLED"
    if ($LASTEXITCODE -ne 0) { Say-Err '装公钥失败'; return }
    $probe = & ssh.exe -o BatchMode=yes -o ConnectTimeout=10 $script:Target 'echo OK'
    if ("$probe" -match 'OK') { Say-Ok '免密已就绪，以后发布不再问密码' }
    else { Say-Warn '免密还没通，检查服务器 /etc/ssh/sshd_config 的 PubkeyAuthentication' }
}

function Show-Menu {
    while ($true) {
        Write-Host ''
        Write-Host '  教务助手 · 公告发布' -ForegroundColor White
        Write-Host "  $($script:Cfg.siteUrl)" -ForegroundColor DarkGray
        Write-Host ''
        Write-Host '  1  发布一条新公告'
        Write-Host '  2  看线上现有公告'
        Write-Host '  3  删掉某条公告'
        Write-Host '  4  只验证线上内容'
        Write-Host '  5  从线上拉回本地副本'
        Write-Host '  6  配置免密登录（第一次用）'
        Write-Host '  0  退出'
        Write-Host ''
        $choice = Read-Host '选一个'
        try {
            if ($choice -eq '1') { Invoke-Publish }
            elseif ($choice -eq '2') { Invoke-List }
            elseif ($choice -eq '3') { Invoke-Remove }
            elseif ($choice -eq '4') { Invoke-Verify }
            elseif ($choice -eq '5') { Invoke-Pull }
            elseif ($choice -eq '6') { Invoke-SetupKey }
            elseif ($choice -eq '0') { return }
            else { Say-Warn '没这个选项' }
        } catch {
            Say-Err $_.Exception.Message
        }
    }
}

if ($Command -eq 'list') { Invoke-List }
elseif ($Command -eq 'publish') { Invoke-Publish }
elseif ($Command -eq 'remove') { Invoke-Remove }
elseif ($Command -eq 'verify') { Invoke-Verify }
elseif ($Command -eq 'pull') { Invoke-Pull }
elseif ($Command -eq 'setup-key') { Invoke-SetupKey }
else { Show-Menu }
