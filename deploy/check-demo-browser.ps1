param([string]$EnvFile = '.tmp/demo/demo.env', [switch]$RecoverPayment, [switch]$GatewayOnly)
$ErrorActionPreference='Stop'
Get-Content -LiteralPath $EnvFile | ForEach-Object {
    if ($_ -match "^(CMS_USER_ADMIN_EMAIL|CMS_USER_ADMIN_PASSWORD|DEMO_CUSTOMER_ONE_PASSWORD)='(.*)'$") {
        [Environment]::SetEnvironmentVariable($Matches[1],$Matches[2])
    }
}
$browser=Start-Process 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe' -ArgumentList '--headless','--disable-gpu','--no-first-run','--remote-debugging-port=59230',"--user-data-dir=$((Resolve-Path .tmp/demo).Path)/edge-$PID",'about:blank' -WindowStyle Hidden -PassThru
try {
    if ($GatewayOnly) { node deploy/check-demo-browser.mjs --gateway-only }
    elseif ($RecoverPayment) { node deploy/check-demo-browser.mjs --recover-payment }
    else { node deploy/check-demo-browser.mjs }
    exit $LASTEXITCODE
} finally { if(!$browser.HasExited){ Stop-Process -Id $browser.Id } }
