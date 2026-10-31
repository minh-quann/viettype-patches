$ErrorActionPreference = 'Stop'
$toolsDir = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..\tools'))
New-Item -ItemType Directory -Force $toolsDir | Out-Null
$downloads = @(
    @('morphe-cli.jar', 'https://github.com/MorpheApp/morphe-desktop/releases/download/v1.20.0/morphe-desktop-1.20.0-all.jar', '679f579b3ad743ac0ca697ef71e57430d00be59411b04494afd1845c43fb79f0'),
    @('r8.jar', 'https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.3.37/r8-8.3.37.jar', '59753e70a74f918389cc87f1b7d66b5c0862932559167425708ded159e3de439'),
    @('gson.jar', 'https://repo.maven.apache.org/maven2/com/google/code/gson/gson/2.13.2/gson-2.13.2.jar', 'dd0ce1b55a3ed2080cb70f9c655850cda86c206862310009dcb5e5c95265a5e0'),
    @('platform34.zip', 'https://dl.google.com/android/repository/platform-34-ext7_r03.zip', '16fdb74c55e59ae3ef52def135aec713508467bd56d7dabcd8c9be31fa8b20f3'),
    @('apktool.jar', 'https://github.com/iBotPeaches/Apktool/releases/download/v3.0.3/apktool_3.0.3.jar', 'dbf930b076c6b9be08d57c449cacefc3bdd6b71ebd59b3066fc0e1f5b14f9423')
)
foreach ($download in $downloads) {
    $target = Join-Path $toolsDir $download[0]
    if (!(Test-Path -LiteralPath $target)) { Invoke-WebRequest $download[1] -OutFile $target }
    if ((Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash.ToLowerInvariant() -ne $download[2]) {
        throw "Tool checksum mismatch: $($download[0])"
    }
}
if (!(Test-Path -LiteralPath (Join-Path $toolsDir 'platform34\android-34\android.jar'))) {
    Expand-Archive -LiteralPath (Join-Path $toolsDir 'platform34.zip') -DestinationPath (Join-Path $toolsDir 'platform34') -Force
}
$apktoolPath = Join-Path $toolsDir 'apktool.jar'
$aaptPath = Join-Path $toolsDir 'aapt2.exe'
& python -c "import sys,zipfile,pathlib; z=zipfile.ZipFile(sys.argv[1]); pathlib.Path(sys.argv[2]).write_bytes(z.read('prebuilt/windows/aapt2.exe'))" $apktoolPath $aaptPath
if ($LASTEXITCODE -ne 0) { throw 'Cannot extract aapt2 for device tests' }
Write-Output 'Pinned build tools are ready. No GitHub credentials were used.'
