$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force build\test | Out-Null
& javac -encoding UTF-8 --release 11 -d build\test src\extension\vn\honor\viettype\Telex.java src\extension\vn\honor\viettype\Lexicon.java tests\CoreTests.java
if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed' }
& java '-Dfile.encoding=UTF-8' -cp build\test CoreTests
if ($LASTEXITCODE -ne 0) { throw 'Core tests failed' }
