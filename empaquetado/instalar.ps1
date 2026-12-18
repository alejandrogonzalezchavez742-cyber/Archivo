# Empaqueta "archivo" como aplicacion de escritorio (con su propio Java)
# y la instala para el usuario actual con acceso directo en el menu Inicio.
# Uso: powershell -ExecutionPolicy Bypass -File empaquetado\instalar.ps1
$ErrorActionPreference = 'Stop'
$proyecto = Split-Path -Parent $PSScriptRoot
$jdk      = 'C:\Program Files\Java\jdk-26.0.2.1'
$mvn      = 'C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd'
$destino  = Join-Path $env:LOCALAPPDATA 'Programs\archivo'
$menu     = Join-Path $env:APPDATA 'Microsoft\Windows\Start Menu\Programs\archivo.lnk'

Set-Location $proyecto
$env:JAVA_HOME = $jdk
Write-Host '1/4 Compilando...'
& $mvn -q clean package
if ($LASTEXITCODE -ne 0) { throw 'Fallo la compilacion' }

Write-Host '2/4 Creando la aplicacion con jpackage...'
$entrada = Join-Path $proyecto 'target\jpackage-input'
$salida  = Join-Path $proyecto 'target\dist'
New-Item -ItemType Directory -Force $entrada | Out-Null
Copy-Item (Join-Path $proyecto 'target\archivo-1.0.jar') $entrada -Force
& "$jdk\bin\jpackage.exe" --type app-image --name archivo --app-version 1.0 `
    --vendor 'archivo' --description 'Convertidor de imagenes y documentos' `
    --input $entrada --main-jar archivo-1.0.jar --main-class com.archivo.Archivo `
    --icon (Join-Path $PSScriptRoot 'archivo.ico') --dest $salida `
    --add-modules 'java.base,java.desktop,java.logging,java.xml,java.naming,java.sql,java.management,java.scripting,jdk.unsupported,jdk.charsets,jdk.zipfs'
if ($LASTEXITCODE -ne 0) { throw 'Fallo jpackage' }

Write-Host "3/4 Instalando en $destino ..."
$abiertos = Get-Process archivo -ErrorAction SilentlyContinue
if ($abiertos) { $abiertos | Stop-Process -Force; $abiertos | Wait-Process -Timeout 15 -ErrorAction SilentlyContinue; Start-Sleep -Seconds 2 }
if (Test-Path $destino) { Remove-Item -Recurse -Force $destino }
Copy-Item -Recurse (Join-Path $salida 'archivo') $destino

Write-Host '4/4 Creando acceso directo en el menu Inicio...'
$sh = New-Object -ComObject WScript.Shell
$lnk = $sh.CreateShortcut($menu)
$lnk.TargetPath = Join-Path $destino 'archivo.exe'
$lnk.WorkingDirectory = $destino
$lnk.IconLocation = (Join-Path $destino 'archivo.exe') + ',0'
$lnk.Description = 'Convertidor de imagenes, documentos y hojas de calculo'
$lnk.Save()
Write-Host 'Listo. Busca "archivo" en el menu Inicio de Windows.'
