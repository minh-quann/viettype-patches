$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force build\artifact-tests | Out-Null
$cliJar = [IO.Path]::GetFullPath('..\tools\morphe-cli.jar')
& javac -encoding UTF-8 --release 11 -cp $cliJar -d build\artifact-tests tests\ArtifactChecks.java
if ($LASTEXITCODE -ne 0) { throw 'Artifact check compilation failed' }
& java '-Dfile.encoding=UTF-8' -cp "build\artifact-tests;$cliJar" ArtifactChecks
if ($LASTEXITCODE -ne 0) { throw 'Artifact checks failed' }
