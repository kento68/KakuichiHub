param([Parameter(Mandatory=$true)][string]$TomcatHome,[Parameter(Mandatory=$true)][string]$MysqlJar)
$ErrorActionPreference='Stop'
# Maven未導入時の検証用ビルド。配布WARへServlet APIを同梱しない。
$projectRoot=Split-Path -Parent $PSScriptRoot
$stage=Join-Path $projectRoot 'target\stage'
$classes=Join-Path $stage 'WEB-INF\classes'
New-Item -ItemType Directory -Force -Path $classes,(Join-Path $stage 'WEB-INF\lib') | Out-Null
Copy-Item -Path (Join-Path $projectRoot 'src\main\webapp\*') -Destination $stage -Recurse -Force
Copy-Item -LiteralPath $MysqlJar -Destination (Join-Path $stage 'WEB-INF\lib\mysql-connector-j-8.2.0.jar') -Force
$sources=Get-ChildItem -LiteralPath (Join-Path $projectRoot 'src\main\java') -Recurse -Filter '*.java' | ForEach-Object FullName
& javac --release 17 -encoding UTF-8 -cp (Join-Path $TomcatHome 'lib\servlet-api.jar') -d $classes $sources
if($LASTEXITCODE -ne 0){throw 'Javaコンパイルに失敗しました。'}
& jar --create --file (Join-Path $projectRoot 'target\WorkHub.war') -C $stage .
if($LASTEXITCODE -ne 0){throw 'WAR生成に失敗しました。'}
Write-Output 'Java 17互換コンパイルとWAR生成が完了しました。'
