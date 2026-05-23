@echo off
echo =====================================================
echo  EventFlow - Database Setup
echo =====================================================
echo.
echo [1/2] Loading schema and seed data into MySQL...
mysql -u root -P 330 "-pSep@2006" < "src\main\resources\db\schema.sql"
if %errorlevel% neq 0 (
    echo ERROR: Failed to load schema. Check your MySQL credentials.
    pause
    exit /b 1
)
echo [OK] Database setup complete!
echo.
echo [2/2] Verifying users table...
mysql -u root -P 330 "-pSep@2006" -e "USE project; SELECT name, email, role FROM users;"
echo.
echo Done! You can now run the application.
pause
