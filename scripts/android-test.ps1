param([switch]$KeepInstalled)
throw 'Device test installation is disabled at the user request. Run checks-ui tests on the PC instead.'
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)
$toolRoot = [IO.Path]::GetFullPath('..\tools')
$androidJar = Join-Path $toolRoot 'platform34\android-34\android.jar'
$cliJar = Join-Path $toolRoot 'morphe-cli.jar'
$r8Jar = Join-Path $toolRoot 'r8.jar'
$aapt = Join-Path $toolRoot 'aapt2.exe'
New-Item -ItemType Directory -Force build\android-test\classes,build\android-test\dex,build\signer,logs | Out-Null
$sources = @(Get-ChildItem src\extension -Recurse -Filter '*.java' | ForEach-Object FullName)
& javac -encoding UTF-8 --release 8 -cp $androidJar -d build\android-test\classes @sources tests\android\RuntimeTests.java
if ($LASTEXITCODE -ne 0) { throw 'Android test compilation failed' }
& jar cf build\android-test\code.jar -C build\android-test\classes .
& java -cp $r8Jar com.android.tools.r8.D8 --release --min-api 26 --lib $androidJar --output build\android-test\dex build\android-test\code.jar
if ($LASTEXITCODE -ne 0) { throw 'Android test DEX compilation failed' }
& $aapt link -o build\android-test\unsigned.apk -I $androidJar --manifest tests\android\AndroidManifest.xml --min-sdk-version 26 --target-sdk-version 34
if ($LASTEXITCODE -ne 0) { throw 'Android test APK creation failed' }
& python scripts\test-apk.py
if ($LASTEXITCODE -ne 0) { throw 'Android test packaging failed' }
if (!(Test-Path build\local-test.p12)) {
    & keytool -genkeypair -keystore build\local-test.p12 -storetype PKCS12 -storepass android -keypass android -alias local-test -dname 'CN=VietType Local Test' -keyalg RSA -keysize 2048 -validity 3650 -noprompt
    if ($LASTEXITCODE -ne 0) { throw 'Cannot create disposable test signing key' }
}
& javac --release 11 -cp $cliJar -d build\signer scripts\SignApk.java
& java -cp "build\signer;$cliJar" SignApk build\local-test.p12 build\android-test\unsigned.apk build\android-test\tests.apk
if ($LASTEXITCODE -ne 0) { throw 'Cannot sign test APK' }
& adb install --no-streaming -r build\android-test\tests.apk
if ($LASTEXITCODE -ne 0) { throw 'Cannot install test APK' }
$testOutput = & adb shell am instrument -w vn.honor.viettype.tests/vn.honor.viettype.tests.RuntimeTests 2>&1
$instrumentCode = $LASTEXITCODE
$testOutput | Write-Output
if (!$KeepInstalled) { & adb uninstall vn.honor.viettype.tests }
if ($instrumentCode -ne 0 -or ($testOutput -join "`n") -notmatch 'PASS [0-9]+ Android runtime assertions') {
    throw 'Android instrumentation failed; see the captured test output'
}
