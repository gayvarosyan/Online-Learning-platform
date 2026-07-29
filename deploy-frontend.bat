@echo off
echo Rebuilding Angular frontend for production...
cd /d "%USERPROFILE%\Documents\online-learning-frontend"
call npm run build
if errorlevel 1 (
    echo Frontend build failed.
    exit /b 1
)

echo Copying build output into the web container's context...
rmdir /s /q "%USERPROFILE%\Documents\microservice\web\dist" 2>nul
xcopy /E /I /Y "dist\online-learning-frontend\browser" "%USERPROFILE%\Documents\microservice\web\dist\browser"

echo Rebuilding and restarting the web container...
cd /d "%USERPROFILE%\Documents\microservice"
docker compose build web
docker compose up -d web

echo Done. Frontend redeployed.
