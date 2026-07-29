@echo off
echo Starting LearnHub backend (Docker Compose)...
docker compose up -d

echo.
echo Waiting for the gateway to become reachable...
:waitloop
curl -s -o nul -w "%%{http_code}" http://localhost:8080/api/courses > "%TEMP%\learnhub_status.txt"
set /p STATUS=<"%TEMP%\learnhub_status.txt"
if not "%STATUS%"=="200" (
    timeout /t 2 /nobreak >nul
    goto waitloop
)

echo Backend is up.
echo.
echo Starting Cloudflare Tunnel (this URL changes every time you run this script)...
echo.
"%USERPROFILE%\cloudflared\cloudflared.exe" tunnel --url http://localhost:8081
