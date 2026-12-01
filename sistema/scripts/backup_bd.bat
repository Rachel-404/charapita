@echo off
setlocal enabledelayedexpansion

REM Respaldo automatizado MySQL - Sistema de Ventas Charapita S.A.C. (RNF-02)
if "%DB_HOST%"=="" set "DB_HOST=localhost"
if "%DB_PORT%"=="" set "DB_PORT=3306"
if "%DB_NAME%"=="" set "DB_NAME=charapita_ventas_db"
if "%DB_USER%"=="" set "DB_USER=root"
if "%BACKUP_DIR%"=="" set "BACKUP_DIR=%~dp0..\backups"
if "%RETENTION_DAYS%"=="" set "RETENTION_DAYS=30"

if not exist "%BACKUP_DIR%" mkdir "%BACKUP_DIR%"

for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyyMMdd_HHmmss"') do set "TS=%%i"
set "BACKUP_FILE=%BACKUP_DIR%\%DB_NAME%_%TS%.sql"

if defined DB_PASSWORD (
    set "MYSQL_PWD=%DB_PASSWORD%"
)

mysqldump --host="%DB_HOST%" --port="%DB_PORT%" --user="%DB_USER%" --single-transaction --routines --triggers --events "%DB_NAME%" > "%BACKUP_FILE%"
set "EXIT_CODE=%ERRORLEVEL%"
set "MYSQL_PWD="

if %EXIT_CODE% neq 0 (
    echo [ERROR] Fallo el respaldo de la base de datos %DB_NAME%. Codigo: %EXIT_CODE%
    if exist "%BACKUP_FILE%" del /q "%BACKUP_FILE%"
    exit /b %EXIT_CODE%
)

REM Retencion de copias antiguas
forfiles /p "%BACKUP_DIR%" /m "*.sql" /d -%RETENTION_DAYS% /c "cmd /c del /q @path" >nul 2>&1

echo [OK] Respaldo generado exitosamente: %BACKUP_FILE%
exit /b 0
