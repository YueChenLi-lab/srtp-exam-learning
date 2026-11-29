param([int]$BackendPort = 1000, [int]$FrontendPort = 5173)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
$javaPath = if ($env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin\java.exe'))) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { (Get-Command java -ErrorAction Stop).Source }
$nodePath = (Get-Command node -ErrorAction Stop).Source
if (!(Test-Path -LiteralPath 'release\app.jar')) { throw 'release/app.jar is missing. Extract the full package first.' }
if (!(Test-Path Env:DB_PASSWORD)) {
  $securePassword = Read-Host 'MySQL password (press Enter if empty)' -AsSecureString
  $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $securePassword).Password
}
$env:SERVER_PORT = "$BackendPort"
$env:FRONTEND_PORT = "$FrontendPort"
New-Item -ItemType Directory -Force -Path 'logs' | Out-Null
$backend = $null
$frontend = $null
try {
  $backend = Start-Process -FilePath $javaPath -ArgumentList @('-jar', '"release/app.jar"') -WorkingDirectory $PSScriptRoot -WindowStyle Hidden -RedirectStandardOutput 'logs\backend.log' -RedirectStandardError 'logs\backend-error.log' -PassThru
  $frontend = Start-Process -FilePath $nodePath -ArgumentList @('"release/server.mjs"') -WorkingDirectory $PSScriptRoot -WindowStyle Hidden -RedirectStandardOutput 'logs\frontend.log' -RedirectStandardError 'logs\frontend-error.log' -PassThru
  Write-Host "Open http://127.0.0.1:$FrontendPort after backend startup."
  Write-Host 'Keep this window open. Press Ctrl+C to stop. Logs: logs/'
  while (!$backend.HasExited -and !$frontend.HasExited) { Start-Sleep -Seconds 1 }
  throw 'A service exited. Check logs/backend-error.log and logs/frontend-error.log.'
} finally {
  if ($null -ne $backend -and !$backend.HasExited) { $backend.Kill(); $backend.WaitForExit() }
  if ($null -ne $frontend -and !$frontend.HasExited) { $frontend.Kill(); $frontend.WaitForExit() }
}
