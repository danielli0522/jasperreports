#!/bin/bash

echo "========================================"
echo "交互式 HTML 树状报表生成器 (Maven)"
echo "========================================"
echo ""

# 设置环境变量
export JAVA_HOME="/Library/Internet Plug-Ins/JavaAppletPlugin.plugin/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
export MAVEN_HOME="/Users/lshl124/Downloads/apache-maven-3.9.11"
export PATH="$MAVEN_HOME/bin:$PATH"

# 进入项目目录
cd "$(dirname "$0")"

# 使用 Maven 运行（自动处理所有依赖）
echo "使用 Maven 运行程序..."
echo ""

mvn -q exec:java \
    -Dexec.mainClass="InteractiveHtmlTreeRunner" \
    -Dexec.classpathScope=runtime \
    -Dexec.cleanupDaemonThreads=false

# 检查运行结果
if [ $? -eq 0 ]; then
    echo ""
    echo "========================================"
    echo "生成完成！"
    echo "========================================"
    echo ""
    echo "正在打开浏览器..."
    open output/TreeReport_Interactive.html
else
    echo ""
    echo "错误: 程序运行失败"
    exit 1
fi
