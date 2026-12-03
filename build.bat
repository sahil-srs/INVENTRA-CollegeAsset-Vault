@echo off
rem Windows build for Inventra CollegeAsset-Vault.
rem Place this file in the project folder (next to the java, cg, ds, coa and lib folders).

cd /d "%~dp0"
rem Optional: force the folder instead of using the location of this file:
rem cd /d "D:\integrate(Final)\CollegeAsset-Vault\CollegeAsset-Vault"

set "PATH=C:\msys64\ucrt64\bin;%PATH%"

echo Building in: %CD%
echo.

echo [Java] compiling...
where javac >nul 2>nul
if errorlevel 1 (
    echo   FAILED: javac not found. Install JDK 17 or 21 and reopen this window.
) else (
    if not exist out mkdir out
    javac -d out java\src\vault\*.java && echo   ok
)

echo [DS] C++ console module...
where g++ >nul 2>nul
if errorlevel 1 (
    echo   SKIPPED: g++ not found. Install MSYS2 and run: pacman -S mingw-w64-ucrt-x86_64-gcc
) else (
    g++ -std=c++11 -Wall ds\ds_module.cpp -o ds\ds_module.exe && echo   ok
)

echo [CG] OpenGL 3D lab...
where g++ >nul 2>nul
if errorlevel 1 (
    echo   SKIPPED: g++ not found.
) else (
    g++ -std=c++11 cg\lab3d.cpp -o cg\lab3d.exe -lfreeglut -lopengl32 -lglu32 && echo   ok
)

echo [COA] assembly module (runs inside WSL)...
where wsl >nul 2>nul
if errorlevel 1 (
    echo   SKIPPED: WSL not installed. Run "wsl --install" once, then inside WSL: sudo apt install nasm
) else (
    wsl bash -c "nasm -f elf64 coa/coa_module.asm -o coa/coa_module.o && ld coa/coa_module.o -o coa/coa_module" && echo   ok
)

echo.
echo Done. Start the app with run.bat
pause