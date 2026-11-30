param([string]$Directory = '.tmp/demo')
$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force $Directory | Out-Null
$directory = (Resolve-Path -LiteralPath $Directory).Path.Replace('\', '/')
$envFile = "$directory/demo.env"
if (Test-Path -LiteralPath $envFile) {
    Write-Output "Using existing demo configuration at $envFile"
    return
}

node -e "const c=require('node:crypto'), f=require('node:fs'), d=process.argv[1]; const k=c.generateKeyPairSync('rsa',{modulusLength:2048,privateKeyEncoding:{type:'pkcs8',format:'pem'},publicKeyEncoding:{type:'spki',format:'pem'}}); f.writeFileSync(d+'/private.pem',k.privateKey,{flag:'wx',mode:0o600}); f.writeFileSync(d+'/public.pem',k.publicKey,{flag:'wx'});" $directory
if ($LASTEXITCODE) { throw 'Could not create demo JWT keys.' }

function New-Secret {
    $bytes = New-Object byte[] 32
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($bytes) } finally { $random.Dispose() }
    -join ($bytes | ForEach-Object { $_.ToString('x2') })
}

$settings = [ordered]@{
    MYSQL_ROOT_PASSWORD = New-Secret
    CMS_USER_ADMIN_EMAIL = 'admin@cms-demo.example'
    CMS_USER_ADMIN_PASSWORD = New-Secret
    CMS_USER_ADMIN_FULL_NAME = 'Demo Administrator'
    CMS_JWT_PUBLIC_KEY_PATH = "$directory/public.pem"
    CMS_USER_JWT_PRIVATE_KEY_PATH = "$directory/private.pem"
    DEMO_CUSTOMER_ONE_PASSWORD = New-Secret
    DEMO_CUSTOMER_TWO_PASSWORD = New-Secret
}
foreach ($service in 'USER','CINEMA','BOOKING','PAYMENT') {
    $settings["CMS_${service}_DB_PASSWORD"] = New-Secret
    $settings["CMS_${service}_FLYWAY_PASSWORD"] = New-Secret
}
foreach ($direction in 'BOOKING_TO_CINEMA','CINEMA_TO_BOOKING','BOOKING_TO_PAYMENT') {
    $settings["CMS_SVC_${direction}_TOKEN"] = New-Secret
}
[IO.File]::WriteAllLines($envFile, @($settings.GetEnumerator() | ForEach-Object { "$($_.Key)='$($_.Value)'" }))
Write-Output "Demo configuration saved at $envFile"
