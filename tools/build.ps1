param([string[]] $Tasks = @(':app:assembleDebug', ':app:testDebugUnitTest', ':app:lintDebug'))
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$previousJavaOptions = $env:JAVA_TOOL_OPTIONS
Push-Location -LiteralPath $projectRoot
try {
    # An absent Unix-socket directory makes the Windows JDK use its supported TCP fallback.
    $socketPath = Join-Path $projectRoot '.gradle\disabled-unix-sockets'
    if (Test-Path -LiteralPath $socketPath) { throw "Expected the fallback socket directory to be absent: $socketPath" }
    $env:JAVA_TOOL_OPTIONS = ($previousJavaOptions + ' "-Djdk.net.unixdomain.tmpdir=' + $socketPath + '"').Trim()
    & (Join-Path $projectRoot 'gradlew.bat') @Tasks --no-daemon --console=plain
    if ($LASTEXITCODE -ne 0) { throw "Gradle failed with exit code $LASTEXITCODE" }
}
finally {
    $env:JAVA_TOOL_OPTIONS = $previousJavaOptions
    Pop-Location
}
