# Windows-only step: MSVC builds player_bridge.dll and jpackage makes the installer.
# Run after: bash scripts/windows-sync.sh
# Output copied by the caller to ~/nuvio/apks/ (see PROGRESS.md).
$ErrorActionPreference = "Stop"
$env:JAVA_HOME = if ($env:NUVIO_WINDOWS_JAVA_HOME) { $env:NUVIO_WINDOWS_JAVA_HOME } else { "$env:USERPROFILE\.local\jdk\jdk-17.0.21+9" }
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$webview = if ($env:NUVIO_WINDOWS_WEBVIEW2) { $env:NUVIO_WINDOWS_WEBVIEW2 } else { "$env:USERPROFILE\.nuget\packages\microsoft.web.webview2\1.0.4078.44" }
$buildDir = if ($env:NUVIO_WINDOWS_BUILD_DIR) { $env:NUVIO_WINDOWS_BUILD_DIR } else { "$env:USERPROFILE\src\nuvio-desktop-build" }
# MSI needs WiX (not on beast). Default matches the known-good Enhanced Windows path: Nuvio.exe.
$task = if ($env:NUVIO_WINDOWS_PACKAGE_TASK) { $env:NUVIO_WINDOWS_PACKAGE_TASK } else { ":composeApp:createDistributable" }
$log = Join-Path $env:TEMP "nuvio-desktop-build.log"

Set-Location $buildDir
$gradleArgs = @(
  $task,
  "-Pnuvio.webview2.dir=$webview",
  "-Pcompose.desktop.packaging.checkJdkVendor=false",
  "--no-configuration-cache",
  "--console=plain"
)
cmd /c "cd /d `"$buildDir`" && .\gradlew.bat $($gradleArgs -join ' ') > `"$log`" 2>&1"
$code = $LASTEXITCODE
Get-Content $log | Select-String -Pattern '^e: |FAILURE|What went wrong|BUILD ' -Context 0,3 | Select-Object -First 40
"exit $code"
Get-ChildItem composeApp\build\compose\binaries -Recurse -Include *.msi,Nuvio.exe -ErrorAction SilentlyContinue |
  Select-Object FullName, Length, LastWriteTime
if ($code -ne 0) { exit $code }
