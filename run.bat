@echo off
cd /d "%~dp0"
java -cp "out;lib\postgresql-42.7.14.jar" vault.Main %*
