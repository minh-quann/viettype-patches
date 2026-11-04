$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$toolsDir = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\tools'))
$cliJar = Join-Path $toolsDir 'morphe-cli.jar'
$r8Jar = Join-Path $toolsDir 'r8.jar'
$androidJar = Join-Path $toolsDir 'platform34\android-34\android.jar'
$gsonJar = Join-Path $toolsDir 'gson.jar'
foreach ($dependency in @($cliJar, $r8Jar, $androidJar, $gsonJar)) {
    if (!(Test-Path -LiteralPath $dependency)) { throw "Missing tool dependency: $dependency. See README.md." }
}
New-Item -ItemType Directory -Force build\patch,build\extension,build\extension-dex,build\patch-dex,build\test,dist,logs | Out-Null
& python -X utf8 scripts\prepare_translations.py
if ($LASTEXITCODE -ne 0) { throw 'Translation validation failed' }
& python -X utf8 scripts\prepare_lexicon.py
if ($LASTEXITCODE -ne 0) { throw 'Dictionary indexing failed' }
& python -X utf8 scripts\translate_hbc.py
if ($LASTEXITCODE -ne 0) { throw 'Hermes localization failed' }
$extensionSources = @(Get-ChildItem src\extension, ..\..\..\shared\glass-core\src\main\java -Recurse -Filter '*.java' | ForEach-Object FullName)
& javac -encoding UTF-8 --release 8 -cp $androidJar -d build\extension @extensionSources
if ($LASTEXITCODE -ne 0) { throw 'Extension compilation failed' }
& jar cf build\extension.jar -C build\extension .
& java -cp $r8Jar com.android.tools.r8.D8 --release --min-api 24 --lib $androidJar --output build\extension-dex build\extension.jar
if ($LASTEXITCODE -ne 0) { throw 'Extension DEX compilation failed' }
$patchSources = @(Get-ChildItem src\patch -Recurse -Filter '*.java' | ForEach-Object FullName)
& javac -encoding UTF-8 --release 11 -cp "$cliJar;$gsonJar" -d build\patch @patchSources
if ($LASTEXITCODE -ne 0) { throw 'Patch compilation failed' }
& jar cf build\patch.jar -C build\patch .
& java -cp $r8Jar com.android.tools.r8.D8 --release --min-api 26 --lib $androidJar --classpath $cliJar --output build\patch-dex build\patch.jar $gsonJar
if ($LASTEXITCODE -ne 0) { throw 'Patch DEX compilation failed' }
& python scripts\package.py
if ($LASTEXITCODE -ne 0) { throw 'Packaging failed' }
& java '-Dfile.encoding=UTF-8' -jar $cliJar list-patches --patches=dist\buwin-keyboard-0.1.2.mpp
if ($LASTEXITCODE -ne 0) { throw 'Morphe failed to load patch bundle' }
