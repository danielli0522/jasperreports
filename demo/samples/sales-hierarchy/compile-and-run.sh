#!/bin/bash

# JasperReports 销售区域层次报表 - 编译和运行脚本

echo "==========================================="
echo "  JasperReports 销售区域层次报表生成器"
echo "==========================================="

# 设置项目根目录
PROJECT_ROOT="$(cd "$(dirname "$0")/../../.." && pwd)"
DEMO_DIR="$(dirname "$0")"

echo "项目根目录: $PROJECT_ROOT"
echo "演示目录: $DEMO_DIR"

# 设置类路径
JASPERREPORTS_JAR="$PROJECT_ROOT/core/target/jasperreports-master-SNAPSHOT.jar"
if [ ! -f "$JASPERREPORTS_JAR" ]; then
    echo "❌ JasperReports JAR文件不存在: $JASPERREPORTS_JAR"
    echo "请先编译JasperReports项目 (mvn clean install -DskipTests)"
    exit 1
fi

LIB_DIR="$PROJECT_ROOT/lib"
if [ ! -d "$LIB_DIR" ]; then
    echo "❌ 依赖库目录不存在: $LIB_DIR"
    exit 1
fi

# 构建类路径
CLASSPATH="$DEMO_DIR/src:$JASPERREPORTS_JAR"
for jar in "$LIB_DIR"/*.jar; do
    if [ -f "$jar" ]; then
        CLASSPATH="$CLASSPATH:$jar"
    fi
done

# 添加扩展模块
for ext_dir in "$PROJECT_ROOT/ext"/*; do
    if [ -d "$ext_dir/target" ]; then
        for jar in "$ext_dir/target"/*.jar; do
            if [ -f "$jar" ]; then
                CLASSPATH="$CLASSPATH:$jar"
            fi
        done
    fi
done

echo "类路径: $CLASSPATH"

# 创建输出目录
mkdir -p "$DEMO_DIR/output"

# 编译Java源代码
echo ""
echo "🔨 编译Java源代码..."
cd "$DEMO_DIR"

if javac -cp "$CLASSPATH" -d . src/*.java; then
    echo "✅ Java编译成功"
else
    echo "❌ Java编译失败"
    exit 1
fi

# 运行报表生成器
echo ""
echo "🚀 运行报表生成器..."

if java -cp "$CLASSPATH:$DEMO_DIR" net.sf.jasperreports.samples.saleshierarchy.SalesHierarchyReportRunner; then
    echo ""
    echo "🎉 报表生成成功！"
    echo ""
    echo "📁 生成的文件位置:"
    echo "   $(realpath "$DEMO_DIR/output")"
    echo ""
    echo "📄 报表文件:"
    for file in "$DEMO_DIR/output"/*; do
        if [ -f "$file" ]; then
            size=$(du -h "$file" | cut -f1)
            echo "   • $(basename "$file") ($size)"
        fi
    done
    echo ""
    echo "💡 使用说明:"
    echo "   • PDF文件: 使用PDF阅读器查看左侧书签面板进行层次导航"
    echo "   • Excel文件: 使用Excel的大纲功能展开/折叠层级数据"
    echo "   • HTML文件: 在浏览器中查看，支持锚点导航"
    echo ""
    echo "🌐 在macOS上可以直接打开文件:"
    echo "   open $(realpath "$DEMO_DIR/output/SalesHierarchyReport.pdf")"
    echo "   open $(realpath "$DEMO_DIR/output/SalesHierarchyReport.xlsx")"
    echo "   open $(realpath "$DEMO_DIR/output/SalesHierarchyReport.html")"

else
    echo "❌ 报表生成失败"
    exit 1
fi