param([string]$Serial)
$ErrorActionPreference = "Stop"
$adbPath = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
if (!(Test-Path -LiteralPath $adbPath)) { $adbPath = (Get-Command adb -ErrorAction Stop).Source }
$deviceArgs = @()
if ($Serial) { $deviceArgs = @("-s", $Serial) }
& $adbPath @deviceArgs get-state
if ($LASTEXITCODE -ne 0) { throw "Conecta el dispositivo; con varios, indica -Serial." }
Write-Host "Dispositivo de prueba:"
& $adbPath @deviceArgs shell getprop ro.product.manufacturer
& $adbPath @deviceArgs shell getprop ro.product.model
Write-Host "Escuchando diagnosticos desde ahora. Reproduce el fallo; Ctrl+C para terminar."
Write-Host "Requiere la version debug actualizada. No muestra textos ni importes de notificaciones."
& $adbPath @deviceArgs logcat -v time -T 1 'PaymentMonitoring:D' '*:S'
if ($LASTEXITCODE -ne 0) { throw "Se interrumpio la conexion ADB." }
