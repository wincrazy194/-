#!/bin/bash
# ============================================
# 氢储运平台 V2.0 — 演示模式一键启动
# 自动加载 .env 中的敏感配置
# ============================================
set -a
source "$(dirname "$0")/.env"
set +a

export JAVA_HOME="C:/Users/wincrazy/.jdks/openjdk-17/jdk-17.0.2"

echo "Starting demo mode..."
echo "  DB: ${DB_HOST}:${DB_PORT}"
echo "  Profile: demo"
echo ""

cd "$(dirname "$0")/hydro-platform"
mvn spring-boot:run -pl hydro-application -Dspring-boot.run.profiles=demo
