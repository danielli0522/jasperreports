#!/bin/bash

echo "========================================"
echo "交互式 HTML 树状报表生成器"
echo "========================================"
echo ""

# 设置 Java 和 Maven 路径
export JAVA_HOME="/Library/Internet Plug-Ins/JavaAppletPlugin.plugin/Contents/Home"
export PATH="$JAVA_HOME/bin:$PATH"
export MAVEN_HOME="/Users/lshl124/Downloads/apache-maven-3.9.11"
export PATH="$MAVEN_HOME/bin:$PATH"

# 检查 Java
echo "检查 Java 环境..."
java -version
if [ $? -ne 0 ]; then
    echo "错误: 未找到 Java，请先安装 Java"
    exit 1
fi
echo ""

# 进入项目目录
cd "$(dirname "$0")"

# 编译 Java 源文件
echo "编译 Java 源文件..."
echo ""

javac -encoding UTF-8 -cp ".:../../../core/target/classes:../../../ext/pdf/target/classes:../../../ext/fonts/target/classes:$HOME/.m2/repository/com/lowagie/itext/2.1.7.js10/itext-2.1.7.js10.jar:$HOME/.m2/repository/commons-collections/commons-collections/3.2.2/commons-collections-3.2.2.jar:$HOME/.m2/repository/commons-logging/commons-logging/1.1.1/commons-logging-1.1.1.jar:$HOME/.m2/repository/commons-beanutils/commons-beanutils/1.9.4/commons-beanutils-1.9.4.jar:$HOME/.m2/repository/com/fasterxml/jackson/core/jackson-core/2.18.2/jackson-core-2.18.2.jar:$HOME/.m2/repository/com/fasterxml/jackson/core/jackson-databind/2.18.2/jackson-databind-2.18.2.jar:$HOME/.m2/repository/com/fasterxml/jackson/core/jackson-annotations/2.18.2/jackson-annotations-2.18.2.jar" \
    src/TreeReportData.java \
    src/TreeReportDataSource.java \
    src/InteractiveHtmlTreeRunner.java

if [ $? -ne 0 ]; then
    echo "错误: 编译失败"
    exit 1
fi

echo "✓ 编译成功"
echo ""

# 运行程序
echo "运行程序..."
echo ""

java -cp ".:src:../../../core/target/classes:../../../ext/pdf/target/classes:../../../ext/fonts/target/classes:$HOME/.m2/repository/com/lowagie/itext/2.1.7.js10/itext-2.1.7.js10.jar:$HOME/.m2/repository/commons-collections/commons-collections/3.2.2/commons-collections-3.2.2.jar:$HOME/.m2/repository/commons-logging/commons-logging/1.1.1/commons-logging-1.1.1.jar:$HOME/.m2/repository/commons-beanutils/commons-beanutils/1.9.4/commons-beanutils-1.9.4.jar:$HOME/.m2/repository/com/fasterxml/jackson/core/jackson-core/2.18.2/jackson-core-2.18.2.jar:$HOME/.m2/repository/com/fasterxml/jackson/core/jackson-databind/2.18.2/jackson-databind-2.18.2.jar:$HOME/.m2/repository/com/fasterxml/jackson/core/jackson-annotations/2.18.2/jackson-annotations-2.18.2.jar" \
    InteractiveHtmlTreeRunner

if [ $? -eq 0 ]; then
    echo ""
    echo "========================================"
    echo "生成完成！"
    echo "========================================"
    echo ""
    echo "生成的文件："
    echo "  1. output/TreeReport_Base.html (基础 HTML)"
    echo "  2. output/TreeReport_Interactive.html (交互式 HTML)"
    echo ""
    echo "在浏览器中打开查看："
    if command -v open &> /dev/null; then
        echo "  正在打开浏览器..."
        open output/TreeReport_Interactive.html
    else
        echo "  请手动打开: $(pwd)/output/TreeReport_Interactive.html"
    fi
else
    echo ""
    echo "错误: 程序运行失败"
    exit 1
fi
