param(
    [Parameter(Mandatory = $true)][string]$ServerDir,
    [Parameter(Mandatory = $true)][string]$JdkHome,
    [Parameter(Mandatory = $true)][ValidatePattern('^[0-9]+(\.[0-9]+)*$')][string]$FoliaVersion,
    [string]$AnnotationsJar = "",
    [int]$JavaRelease = 25
)

$ErrorActionPreference = "Stop"
$server = (Resolve-Path -LiteralPath $ServerDir).Path
$jdk = (Resolve-Path -LiteralPath $JdkHome).Path
$plugins = Join-Path $server "plugins"
$libraries = Join-Path $server "libraries"
if (-not (Test-Path -LiteralPath $plugins)) { throw "No plugins directory under ServerDir: $server" }
if (-not (Test-Path -LiteralPath $libraries)) { throw "No libraries directory under ServerDir: $server" }

$brewery = Get-ChildItem -LiteralPath $plugins -Filter "BreweryX-*.jar" -File |
    Where-Object { $_.Name -notmatch "(sources|javadoc)" } |
    Select-Object -First 1 -ExpandProperty FullName
if (-not $brewery) { throw "BreweryX-*.jar was not found in $plugins" }

$libraryJars = @(Get-ChildItem -LiteralPath $libraries -Recurse -Filter "*.jar" -File)
$api = $libraryJars | Where-Object { $_.Name -match "^(paper-api|folia-api)-" } |
    Select-Object -First 1 -ExpandProperty FullName
if (-not $api) { throw "paper-api or folia-api was not found in $libraries" }

if (-not $AnnotationsJar) {
    $foundAnnotations = $libraryJars | Where-Object { $_.Name -match "^annotations-.*\.jar$" } |
        Select-Object -First 1 -ExpandProperty FullName
    if ($foundAnnotations) { $AnnotationsJar = $foundAnnotations }
}
if ($AnnotationsJar -and -not (Test-Path -LiteralPath $AnnotationsJar)) {
    throw "AnnotationsJar was not found: $AnnotationsJar"
}

$javac = Join-Path $jdk "bin\javac.exe"
$jarTool = Join-Path $jdk "bin\jar.exe"
if (-not (Test-Path -LiteralPath $javac) -or -not (Test-Path -LiteralPath $jarTool)) {
    throw "javac.exe and jar.exe were not found under JdkHome\bin"
}

$sourceRoot = Join-Path $PSScriptRoot "src\main\java"
$sources = @(Get-ChildItem -LiteralPath $sourceRoot -Recurse -Filter "*.java" -File | ForEach-Object { $_.FullName })
if ($sources.Count -eq 0) { throw "No Java sources under $sourceRoot" }
$resourceRoot = Join-Path $PSScriptRoot "src\main\resources"
$resourceFiles = @(Get-ChildItem -LiteralPath $resourceRoot -Recurse -File -ErrorAction SilentlyContinue)

$classpath = @($brewery) + @($libraryJars | ForEach-Object { $_.FullName })
if ($AnnotationsJar) { $classpath += (Resolve-Path -LiteralPath $AnnotationsJar).Path }
$classpathText = $classpath -join [IO.Path]::PathSeparator

$classes = Join-Path $PSScriptRoot "build\classes"
$dist = Join-Path $PSScriptRoot "dist"
if (Test-Path -LiteralPath $classes) { Remove-Item -LiteralPath $classes -Recurse -Force }
New-Item -ItemType Directory -Path $classes -Force | Out-Null
New-Item -ItemType Directory -Path $dist -Force | Out-Null

Write-Host "Compiling with $javac"
& $javac "--release" $JavaRelease -encoding UTF-8 -parameters -cp $classpathText -d $classes @sources
if ($LASTEXITCODE -ne 0) { throw "javac failed with exit code $LASTEXITCODE" }
foreach ($resource in $resourceFiles) {
    $relative = $resource.FullName.Substring($resourceRoot.Length).TrimStart('\', '/')
    $target = Join-Path $classes $relative
    $parent = Split-Path -Parent $target
    if (-not (Test-Path -LiteralPath $parent)) { New-Item -ItemType Directory -Path $parent -Force | Out-Null }
    Copy-Item -LiteralPath $resource.FullName -Destination $target -Force
}

$output = Join-Path $dist "BreweryX-CraftEngine-Bridge-1.5.0-folia$FoliaVersion.jar"
if (Test-Path -LiteralPath $output) { Remove-Item -LiteralPath $output -Force }
& $jarTool --create --file $output -C $classes .
if ($LASTEXITCODE -ne 0) { throw "jar failed with exit code $LASTEXITCODE" }

Write-Host "Built: $output"
Get-FileHash -LiteralPath $output -Algorithm SHA256 | Format-List
