$ErrorActionPreference = 'Stop'
$projectDir = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\checks-ui'))
& (Join-Path $projectDir 'gradlew.bat') -p $projectDir test --console=plain
if ($LASTEXITCODE -ne 0) { throw 'Desktop layout checks failed' }
