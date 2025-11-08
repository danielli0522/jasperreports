#!/bin/bash

# JasperReports 交叉报表 Web 浏览器启动脚本
# 用法: ./start-web-viewer.sh [--port 8080] [--debug]

cd "$(dirname "$0")"

echo "========================================="
echo " JasperReports 交叉报表 Web 浏览器"
echo "========================================="
echo ""

# 检查并设置 Maven
if ! command -v mvn &> /dev/null; then
    if [ -d "/Users/lshl124/Downloads/apache-maven-3.9.11" ]; then
        export PATH="/Users/lshl124/Downloads/apache-maven-3.9.11/bin:$PATH"
        echo "✓ Maven 已配置"
    else
        echo "✗ 错误: 未找到 Maven"
        exit 1
    fi
fi

# 检查并设置 JAVA_HOME
if [ -z "$JAVA_HOME" ]; then
    if [ -d "/Library/Internet Plug-Ins/JavaAppletPlugin.plugin/Contents/Home" ]; then
        export JAVA_HOME="/Library/Internet Plug-Ins/JavaAppletPlugin.plugin/Contents/Home"
        export PATH="$JAVA_HOME/bin:$PATH"
        echo "✓ Java 已配置: $JAVA_HOME"
    fi
fi

echo ""
echo "步骤 1/3: 编译项目..."
mvn clean compile -q -DskipTests
if [ $? -ne 0 ]; then
    echo "✗ 编译失败"
    exit 1
fi
echo "✓ 编译成功"

echo ""
echo "步骤 2/3: 编译报表..."
echo "正在编译报表文件..."

echo ""
echo "步骤 3/3: 启动 Web 服务器..."
echo "正在启动服务器 (使用 Ctrl+C 停止)..."
echo ""
echo "========================================="
echo ""

# 使用Maven来运行，它会自动处理所有依赖
mvn exec:java -Dexec.mainClass="CrosstabServer" -Dexec.classpathScope="compile" -Dexec.args="$*"

echo ""
echo "服务器已停止"
