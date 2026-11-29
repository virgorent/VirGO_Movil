<#
.SYNOPSIS
    Ejecuta la suite de pruebas automatizadas de VirGo en un dispositivo físico (spec 039).

.DESCRIPTION
    1. Verifica que haya exactamente un dispositivo conectado por adb y desbloqueado.
    2. Corre :app:connectedDebugAndroidTest (instala la app y la suite, y prueba en el celular).
    3. Muestra el resumen y la ruta del reporte HTML.

    Las pruebas de sesión del cliente necesitan una cuenta de pruebas (rol cliente). Se toman de
    las variables de entorno VIRGO_E2E_EMAIL y VIRGO_E2E_PASSWORD; sin ellas esas pruebas se omiten.
    Nunca escribas la cuenta en este archivo ni en el repositorio.

.EXAMPLE
    cd VirGo-Movil
    .\scripts\pruebas-dispositivo.ps1

.EXAMPLE
    $env:VIRGO_E2E_EMAIL = "<correo de la cuenta de pruebas>"
    $env:VIRGO_E2E_PASSWORD = "<contraseña>"
    .\scripts\pruebas-dispositivo.ps1 -Abrir
#>
[CmdletBinding()]
param(
    # Abre el reporte HTML en el navegador al terminar.
    [switch]$Abrir
)

$ErrorActionPreference = 'Stop'
$proyecto = Split-Path -Parent $PSScriptRoot
Set-Location $proyecto

# 1. Dispositivo
$adb = Get-Command adb -ErrorAction SilentlyContinue
if (-not $adb) {
    $sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
    $adbPath = Join-Path $sdk 'platform-tools\adb.exe'
    if (-not (Test-Path $adbPath)) { throw "No se encontró adb. Instala Android SDK Platform-Tools o define ANDROID_HOME." }
    $adb = $adbPath
} else {
    $adb = $adb.Source
}

$dispositivos = & $adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '\tdevice$' }
if (-not $dispositivos) {
    throw "No hay ningún dispositivo listo. Conecta el celular por USB, activa la depuración USB y acepta la huella de la computadora."
}
if (@($dispositivos).Count -gt 1) {
    throw "Hay más de un dispositivo conectado. Deja solo el celular de la prueba."
}
$serie = ($dispositivos -split "`t")[0]
$modelo = (& $adb -s $serie shell getprop ro.product.model).Trim()
$android = (& $adb -s $serie shell getprop ro.build.version.release).Trim()
Write-Host "Dispositivo: $modelo (Android $android, $serie)" -ForegroundColor Cyan
Write-Host "Mantén el celular desbloqueado y con la pantalla encendida, y no lo toques durante la prueba." -ForegroundColor Yellow

# 2. Cuenta de pruebas (opcional) por argumentos de instrumentación, sin escribirla en disco
$argumentos = @(':app:connectedDebugAndroidTest', '--console=plain')
if ($env:VIRGO_E2E_EMAIL -and $env:VIRGO_E2E_PASSWORD) {
    $argumentos += "-Pandroid.testInstrumentationRunnerArguments.virgoEmail=$($env:VIRGO_E2E_EMAIL)"
    $argumentos += "-Pandroid.testInstrumentationRunnerArguments.virgoPassword=$($env:VIRGO_E2E_PASSWORD)"
    Write-Host "Cuenta de pruebas: definida (se ejecutan las pruebas de sesión)." -ForegroundColor Cyan
} else {
    Write-Host "Cuenta de pruebas: no definida (las pruebas de sesión se omiten)." -ForegroundColor Yellow
}

$env:ANDROID_SERIAL = $serie
$inicio = Get-Date
# Sin resultados viejos: el resumen cuenta solo esta corrida.
Remove-Item 'app\build\outputs\androidTest-results\connected' -Recurse -Force -ErrorAction SilentlyContinue
& .\gradlew.bat @argumentos
$codigo = $LASTEXITCODE
$duracion = [int]((Get-Date) - $inicio).TotalSeconds

# 3. Resumen
$resultados = Get-ChildItem 'app\build\outputs\androidTest-results\connected' -Recurse -Filter 'TEST-*.xml' -ErrorAction SilentlyContinue
$total = 0; $fallas = 0; $omitidas = 0
foreach ($archivo in $resultados) {
    [xml]$xml = Get-Content -LiteralPath $archivo.FullName -Encoding UTF8
    # AGP escribe <testsuites> con los totales; versiones anteriores, un solo <testsuite>.
    $suite = if ($xml.testsuites) { $xml.testsuites } else { $xml.testsuite }
    $total += [int]$suite.tests
    $fallas += [int]$suite.failures + [int]$suite.errors
    $omitidas += [int]$suite.skipped
}
$reporte = Join-Path $proyecto 'app\build\reports\androidTests\connected\debug\index.html'
if (-not (Test-Path $reporte)) { $reporte = Join-Path $proyecto 'app\build\reports\androidTests\connected\index.html' }

Write-Host ''
Write-Host "Pruebas: $total · Correctas: $($total - $fallas - $omitidas) · Fallidas: $fallas · Omitidas: $omitidas · Tiempo: $duracion s" -ForegroundColor ($(if ($codigo -eq 0) { 'Green' } else { 'Red' }))
Write-Host "Reporte: $reporte"
if ($Abrir -and (Test-Path $reporte)) { Start-Process $reporte }

exit $codigo
