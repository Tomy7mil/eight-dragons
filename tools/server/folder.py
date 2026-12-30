"""The folder with the two servers for a Windows PC, and the one for the friends:
python3 folder.py <eight_dragons.jar> <folder with the jars of Curios and JEI> <out folder>, after build.sh and ../../ordeal have been built."""
import sys, zipfile
from pathlib import Path
W=Path(__file__).resolve().parents[2]; S=Path(__file__).with_name('folder'); OUT=Path(sys.argv[3]); D='servidores/'
MODS=[Path(sys.argv[1])]+sorted(p for p in Path(sys.argv[2]).glob('*.jar') if p.name.startswith(('curios','jei','mezz')))
# no accents in the scripts: the old console of Windows shows them wrong
JAVA=r'''@echo off
rem  java.bat 25 epsilon | java.bat 21 delta : busca ese Java, el instalado o el que trae el propio Minecraft
set "JAVA="
set "QUIERO=%~1"
call :mira java
if defined JAVA exit /b 0
for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\*%~1*" "%ProgramFiles%\Java\*%~1*" "%ProgramFiles%\Microsoft\*%~1*") do if not defined JAVA call :mira "%%~D\bin\java.exe"
for %%R in (
  "%LOCALAPPDATA%\Packages\Microsoft.4297127D64EC6_8wekyb3d8bbwe\LocalCache\Local\runtime"
  "%ProgramFiles(x86)%\Minecraft Launcher\runtime"
  "%APPDATA%\.minecraft\runtime"
  "%USERPROFILE%\curseforge\minecraft\Install\runtime"
) do if not defined JAVA call :mira "%%~R\java-runtime-%~2\windows-x64\java-runtime-%~2\bin\java.exe"
if defined JAVA exit /b 0
echo.
echo  No encuentro Java %~1, y este servidor lo necesita.
echo  1. Entra en  https://adoptium.net/temurin/releases/?version=%~1
echo  2. Descarga el .msi de Windows x64 e instalalo.
echo  3. Vuelve a abrir este archivo.
echo.
exit /b 1

:mira
"%~1" -version 2>&1 | findstr /r /c:"version .%QUIERO%" >nul 2>&1
if not errorlevel 1 set "JAVA=%~1"
exit /b 0
'''
def bat(title,ver,run,what):
    return f'''@echo off
title {title}
cd /d "%~dp0"
call herramientas\\java.bat {ver} {run}
if errorlevel 1 goto fin
"%JAVA%" -jar herramientas\\anfitrion.jar {what}
:fin
echo.
pause
'''
COPY=r'''@echo off
title Copia de seguridad de Cobbleverse
cd /d "%~dp0"
if not exist cobbleverse\world\level.dat (
  echo  Todavia no hay mundo de Cobbleverse.
  goto fin
)
echo  El servidor de Cobbleverse tiene que estar CERRADO.
choice /c SN /m " Esta cerrado"
if errorlevel 2 goto fin
for /f %%F in ('powershell -NoProfile -Command "Get-Date -Format yyyy-MM-dd_HH-mm"') do set "HOY=%%F"
robocopy cobbleverse\world "copias\%HOY%" /e /xf session.lock /njh /njs /ndl /nfl >nul
if errorlevel 8 (echo  La copia ha fallado.) else (echo  Copia guardada en copias\%HOY%)
:fin
echo.
pause
'''
bats={'herramientas/java.bat':JAVA,'1-INSTALAR-EIGHT-DRAGONS.bat':bat('Eight Dragons - Instalar','25','epsilon','instalar-dragones'),'2-INICIAR-EIGHT-DRAGONS.bat':bat('Eight Dragons (para cerrarlo escribe: stop)','25','epsilon','dragones'),
 '3-INSTALAR-COBBLEVERSE.bat':bat('Cobbleverse - Instalar','21','delta','instalar-cobbleverse'),'4-INICIAR-COBBLEVERSE.bat':bat('Cobbleverse (para cerrarlo escribe: stop)','21','delta','cobbleverse'),'5-COPIA-DE-COBBLEVERSE.bat':COPY}
dos=lambda t:t.replace('\r\n','\n').replace('\n','\r\n').encode('utf-8'); BOM=b'\xef\xbb\xbf'; DF,ST=zipfile.ZIP_DEFLATED,zipfile.ZIP_STORED
OUT.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(OUT/'servidores.zip','w') as z:
    for n,t in bats.items():
        assert t.isascii(),n
        z.writestr(D+n,dos(t),DF)
    z.writestr(D+'LEEME.txt',BOM+dos((S/'LEEME.txt').read_text()),DF)
    z.writestr(D+'ajustes.txt',BOM+dos((S/'ajustes.txt').read_text()),DF); z.writestr(D+'amigos.txt',BOM+dos((S/'amigos.txt').read_text()),DF)
    z.write(W/'tools/server/build/anfitrion.jar',D+'herramientas/anfitrion.jar',ST)
    for m in MODS+[next((W/'ordeal/build/libs').glob('dragon_ordeal-*.jar'))]: z.write(m,D+'eight-dragons/mods/'+m.name,ST)
with zipfile.ZipFile(OUT/'para-los-amigos.zip','w') as z:
    z.writestr('LEEME.txt',BOM+dos((S/'para-los-amigos.txt').read_text()),DF)
    for m in MODS: z.write(m,'mods/'+m.name,ST)
