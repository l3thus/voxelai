# Run from PowerShell on the PC that owns the signing key. No network access.
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
$tools = Join-Path $root 'veri\android-tools'
$jdk = (Get-ChildItem -LiteralPath $tools -Directory -Filter 'jdk-17*' | Select-Object -First 1).FullName
$sdk = Join-Path $tools 'android-15'
$platform = Join-Path $tools 'android-35\android.jar'
$out = Join-Path $tools ('build-' + [Guid]::NewGuid().ToString('N'))
$keyDir = Join-Path $root 'veri\android-imza'
$dest = Join-Path $root 'Voxel.apk'
function Invoke-BuildStep($program, [string[]]$arguments) {
    & $program @arguments
    if ($LASTEXITCODE -ne 0) { throw "$program failed ($LASTEXITCODE)" }
}
foreach ($dir in @($out,"$out\classes","$out\dex","$out\web",$keyDir)) {
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
}
foreach ($file in 'app.js','aktar.js','baglanti.js','index.html','style.css') {
    Copy-Item -LiteralPath "$root\web\$file" -Destination "$out\web"
}
foreach ($file in 'gece.js','logo.svg','peerjs.min.js','peerjs.LICENSE.txt') {
    Copy-Item -LiteralPath "$root\web\$file" -Destination "$out\web"
}
$java = Join-Path $jdk 'bin\java.exe'
Invoke-BuildStep "$jdk\bin\javac.exe" @('-encoding','UTF-8','-source','17','-target','17','-cp',$platform,'-d',"$out\classes","$PSScriptRoot\Main.java")
$classes = (Get-ChildItem -LiteralPath "$out\classes" -Filter '*.class' -Recurse).FullName
Invoke-BuildStep $java (@('-cp',"$sdk\lib\d8.jar",'com.android.tools.r8.D8','--min-api','28','--lib',$platform,'--output',"$out\dex") + $classes)
Invoke-BuildStep "$sdk\aapt2.exe" @('compile','--dir',"$PSScriptRoot\res",'-o',"$out\res.zip")
Invoke-BuildStep "$sdk\aapt2.exe" @('link',"$out\res.zip",'-I',$platform,'--manifest',"$PSScriptRoot\AndroidManifest.xml",'-A',"$out\web",'-o',"$out\app.zip")
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::Open("$out\app.zip",'Update')
try {
    [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip,"$out\dex\classes.dex",'classes.dex') | Out-Null
} finally { $zip.Dispose() }
Invoke-BuildStep "$sdk\zipalign.exe" @('-f','4',"$out\app.zip","$out\aligned.apk")
$store = "$keyDir\voxel.p12"
$secret = "$keyDir\pass.dpapi"
if (!(Test-Path -LiteralPath $secret)) {
    if (Test-Path -LiteralPath $store) { throw 'Signing password missing' }
    $bytes = New-Object byte[] 32
    $generator = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $generator.GetBytes($bytes) } finally { $generator.Dispose() }
    ConvertTo-SecureString ([Convert]::ToBase64String($bytes)) -AsPlainText -Force |
        ConvertFrom-SecureString | Set-Content -LiteralPath $secret
}
try {
    $password = Get-Content -LiteralPath $secret | ConvertTo-SecureString
    $env:VOXEL_APK_PASS = [Net.NetworkCredential]::new('', $password).Password
    if (!(Test-Path -LiteralPath $store)) {
        Invoke-BuildStep "$jdk\bin\keytool.exe" @('-genkeypair','-keystore',$store,'-alias','voxel','-keyalg','RSA','-keysize','3072','-validity','10000','-dname','CN=Voxel Local','-storepass:env','VOXEL_APK_PASS')
    }
    Invoke-BuildStep $java @('-jar',"$sdk\lib\apksigner.jar",'sign','--ks',$store,'--ks-pass','env:VOXEL_APK_PASS','--out',"$out\Voxel.apk","$out\aligned.apk")
} finally {
    Remove-Item -LiteralPath Env:VOXEL_APK_PASS -ErrorAction SilentlyContinue
}
Invoke-BuildStep $java @('-jar',"$sdk\lib\apksigner.jar",'verify','--verbose','--print-certs',"$out\Voxel.apk")
Invoke-BuildStep "$sdk\zipalign.exe" @('-c','4',"$out\Voxel.apk")
Invoke-BuildStep "$sdk\aapt.exe" @('dump','badging',"$out\Voxel.apk") | Select-String "^(package:|sdkVersion:|targetSdkVersion:|launchable-activity:)"
Copy-Item -LiteralPath "$out\Voxel.apk" -Destination $dest -Force
Get-FileHash -LiteralPath $dest | Format-List
