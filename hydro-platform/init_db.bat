@echo off
chcp 65001 >nul

set MYSQL_EXE="E:\MySQL\MySQL Server 8.0\bin\mysql.exe"
set MYSQL_PWD=000000

echo [Step 1] Drop old database and recreate ...
%MYSQL_EXE% -u root -p%MYSQL_PWD% -e "DROP DATABASE IF EXISTS hc_platform; CREATE DATABASE hc_platform DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;"
if %errorlevel% neq 0 (
    echo [FAIL] Database creation failed.
    pause
    exit /b 1
)
echo [OK] Database hc_platform ready.

echo [Step 2] Importing DDL tables ...
%MYSQL_EXE% -u root -p%MYSQL_PWD% hc_platform < "E:\chuqingyunV2.0\sql\init_hc_platform.sql"
if %errorlevel% neq 0 (
    echo [FAIL] DDL import failed.
    pause
    exit /b 1
)
echo [OK] All tables created.

echo [Step 3] Inserting test account (admin/123456) ...
%MYSQL_EXE% -u root -p%MYSQL_PWD% hc_platform -e "INSERT IGNORE INTO sys_tenant(id,name,credit_code,enterprise_type,status) VALUES(1,'TestCorp','91110000TEST000001','INTEGRATED',1); INSERT IGNORE INTO sys_user(id,tenant_id,username,password,real_name,status,role_id) VALUES(1,1,'admin','$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6CQAILjJPQKzUbEvIeb66r.DC','admin',1,1); INSERT IGNORE INTO sys_user_role(user_id,role_id) VALUES(1,1);"
echo [OK] Test account ready: admin / 123456

echo.
echo ======= ALL DONE =======
echo Now run: mvn spring-boot:run -pl hydro-application
echo Then open: http://localhost:8080/doc.html
pause
