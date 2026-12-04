param(
    [switch] $Test,
    [switch] $Launch
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$distRoot = Join-Path $projectRoot 'dist'
$buildRoot = Join-Path $projectRoot 'out'

$compiler = $null
if ($env:JAVA_HOME) {
    $candidate = Join-Path $env:JAVA_HOME 'bin/javac'
    if (Test-Path -LiteralPath "$candidate.exe" -PathType Leaf) { $compiler = "$candidate.exe" }
    elseif (Test-Path -LiteralPath $candidate -PathType Leaf) { $compiler = $candidate }
}
if (!$compiler) {
    $compiler = (Get-Command javac -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1).Source
}
if (!$compiler) { throw 'Install JDK 17 or later and set JAVA_HOME or add its bin directory to PATH.' }

$jdkBin = Split-Path -Parent $compiler
$java = Join-Path $jdkBin 'java'
$jar = Join-Path $jdkBin 'jar'
$javaw = Join-Path $jdkBin 'javaw.exe'
New-Item -ItemType Directory -Force -Path $buildRoot, $distRoot | Out-Null
$buildRoot = (Resolve-Path -LiteralPath $buildRoot).Path
$staging = Join-Path $buildRoot ('build-' + [Guid]::NewGuid().ToString('N'))
$classes = Join-Path $staging 'classes'
New-Item -ItemType Directory -Path $classes | Out-Null

try {
    $sources = Get-ChildItem -LiteralPath (Join-Path $projectRoot 'src') -Recurse -Filter '*.java'
    & $compiler --release 17 -encoding UTF-8 -d $classes $sources.FullName
    if ($LASTEXITCODE -ne 0) { throw 'Java compilation failed.' }

    Copy-Item -Path (Join-Path $projectRoot 'resources/*') -Destination $classes -Recurse -Force
    $stagedJar = Join-Path $staging 'MiniRPG.jar'
    & $jar --create --file $stagedJar --main-class miniRPG.Main -C $classes .
    if ($LASTEXITCODE -ne 0) { throw 'JAR packaging failed.' }

    if ($Test) {
        & $java --class-path $stagedJar (Join-Path $projectRoot 'tests/BloodyRpgSmoke.java')
        if ($LASTEXITCODE -ne 0) { throw 'Gameplay checks failed.' }
    }

    $distJar = Join-Path $distRoot 'MiniRPG.jar'
    Copy-Item -LiteralPath $stagedJar -Destination $distJar -Force
    Copy-Item -LiteralPath (Join-Path $projectRoot 'web/index.html') -Destination $distRoot -Force
    Copy-Item -LiteralPath (Join-Path $projectRoot 'resources/branding/bloodyrpg-icon.svg') -Destination $distRoot -Force
    Write-Host "Built $distJar"

    if ($Launch) {
        Start-Process -FilePath $javaw -ArgumentList '-jar', ('"{0}"' -f $distJar)
    }
} finally {
    $resolvedStaging = (Resolve-Path -LiteralPath $staging).Path
    if ((Split-Path -Parent $resolvedStaging) -eq $buildRoot) {
        Remove-Item -LiteralPath $resolvedStaging -Recurse -Force
    }
}
