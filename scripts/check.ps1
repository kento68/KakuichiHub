param([Parameter(Mandatory=$true)][string]$TomcatHome)
$ErrorActionPreference='Stop'
$projectRoot=Split-Path -Parent $PSScriptRoot
$classes=Join-Path $projectRoot 'target\stage\WEB-INF\classes'
$tests=Join-Path $projectRoot 'target\test-classes'
New-Item -ItemType Directory -Force -Path $tests | Out-Null
$sources=Get-ChildItem -LiteralPath (Join-Path $projectRoot 'src\test\java') -Recurse -Filter '*.java' | ForEach-Object FullName
& javac --release 17 -encoding UTF-8 -cp "$classes;$(Join-Path $TomcatHome 'lib\servlet-api.jar')" -d $tests $sources
if($LASTEXITCODE -ne 0){throw 'テストコンパイルに失敗しました。'}
& java -cp "$tests;$classes" com.kakuichi.hub.CoreChecks
if($LASTEXITCODE -ne 0){throw '境界値検証に失敗しました。'}
