param(
    [string]$App = "",
    [string]$Task = "",
    [string]$Id = "",
    [string]$Status = "",
    [int]$Port = 18921,
    [string]$Token = ""
)

$raw = ""
try {
    $reader = New-Object System.IO.StreamReader([Console]::OpenStandardInput(), [System.Text.Encoding]::UTF8, $true)
    $raw = $reader.ReadToEnd()
    $reader.Dispose()
} catch {
    $raw = ""
}

$data = $null
if (-not [string]::IsNullOrWhiteSpace($raw)) {
    try {
        $data = $raw | ConvertFrom-Json
    } catch {
        $data = $null
    }
}

function Get-FirstProperty($obj, [string[]]$keys) {
    if ($null -eq $obj) { return "" }
    foreach ($key in $keys) {
        $prop = $obj.PSObject.Properties[$key]
        if ($null -ne $prop -and $null -ne $prop.Value) {
            $value = [string]$prop.Value
            if (-not [string]::IsNullOrWhiteSpace($value)) { return $value }
        }
    }
    return ""
}

function Get-ProjectName($obj) {
    $cwd = Get-FirstProperty $obj @("cwd", "working_directory")
    if (-not [string]::IsNullOrWhiteSpace($cwd)) {
        return Split-Path -Path $cwd -Leaf
    }
    $rootsProp = $obj.PSObject.Properties["workspace_roots"]
    if ($null -ne $rootsProp -and $null -ne $rootsProp.Value -and $rootsProp.Value.Count -gt 0) {
        return Split-Path -Path ([string]$rootsProp.Value[0]) -Leaf
    }
    return "workspace"
}

function Limit-Length([string]$value, [int]$max) {
    if ($value.Length -le $max) { return $value }
    return $value.Substring(0, $max) + "..."
}

function Get-ShortTask([string]$value, [int]$max) {
    foreach ($line in ($value -split "`n")) {
        $trimmed = $line.Trim()
        if ([string]::IsNullOrWhiteSpace($trimmed)) { continue }
        # 跳过非正文行：表格、标题、引用、分隔线
        if ($trimmed -match '^\||^#|^>|^-{3,}$|^\*{3,}$|^=+$') { continue }
        # 剥离 Markdown 修饰符
        $plain = ($trimmed -replace '\*\*|\*|`|~~', '').Trim()
        if ([string]::IsNullOrWhiteSpace($plain)) { continue }
        # 截断同行尾部的 skill/专家标注，只留关键信息
        $cutIndex = $plain.IndexOf('本次调用')
        if ($cutIndex -gt 0) { $plain = $plain.Substring(0, $cutIndex).Trim() }
        if ([string]::IsNullOrWhiteSpace($plain)) { continue }
        # 跳过 AI 对话的元信息行（能力标注等），只留正文关键信息
        if ($plain -match '能力标注|调用能力|内嵌技能|专家「|minecraft-mod|Skill 标注') { continue }
        return Limit-Length $plain $max
    }
    return ""
}

if ([string]::IsNullOrWhiteSpace($App)) {
    $App = Get-FirstProperty $data @("app", "appName", "source", "application", "client")
}
if ([string]::IsNullOrWhiteSpace($App)) { $App = "unknown" }

if ([string]::IsNullOrWhiteSpace($Task)) {
    $Task = Get-FirstProperty $data @("task", "message", "description", "title", "last_assistant_message", "prompt")
}
$Task = Get-ShortTask $Task 50
if ([string]::IsNullOrWhiteSpace($Task) -and $null -ne $data) {
    $status = Get-FirstProperty $data @("status")
    if (-not [string]::IsNullOrWhiteSpace($status)) {
        $Task = "一轮任务已完成 · $(Get-ProjectName $data)"
    } else {
        $hookEvent = Get-FirstProperty $data @("hook_event_name")
        if (-not [string]::IsNullOrWhiteSpace($hookEvent)) {
            $Task = "一轮任务已结束 · $(Get-ProjectName $data)"
        }
    }
}
if ([string]::IsNullOrWhiteSpace($Task)) {
    $Task = if (-not [string]::IsNullOrWhiteSpace($raw)) { Get-ShortTask $raw 40 } else { "任务完成" }
}
$Task = Limit-Length $Task 50

if ([string]::IsNullOrWhiteSpace($Id)) {
    $Id = Get-FirstProperty $data @("id", "eventId", "conversation_id", "generation_id", "session_id")
}

if ([string]::IsNullOrWhiteSpace($Status)) {
    # 按事件类型推断状态：Stop=已完成；Notification=应用在等待用户输入/确认
    $hookEvent = Get-FirstProperty $data @("hook_event_name")
    switch ($hookEvent.ToLowerInvariant()) {
        "notification" { $Status = "needs_input" }
        "permission_request" { $Status = "needs_input" }
        "input_request" { $Status = "needs_input" }
        default { $Status = "completed" }
    }
}

$payload = @{
    app    = $App
    task   = $Task
    id     = $Id
    status = $Status
} | ConvertTo-Json -Compress

$body = [System.Text.Encoding]::UTF8.GetBytes($payload)
$headers = @{ "Content-Type" = "application/json; charset=utf-8" }
if (-not [string]::IsNullOrWhiteSpace($Token)) {
    $headers["X-TaskBeacon-Token"] = $Token
}

try {
    Invoke-RestMethod -Uri "http://127.0.0.1:$Port/notify" -Method Post -Headers $headers -Body $body -TimeoutSec 3 | Out-Null
} catch {
    exit 0
}
exit 0
