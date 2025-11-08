#!/bin/bash

# JasperReports 销售区域层次报表 - Maven运行脚本

echo "==========================================="
echo "  JasperReports 销售区域层次报表生成器"
echo "  (使用Maven构建和运行)"
echo "==========================================="

# 设置项目根目录
PROJECT_ROOT="$(cd "$(dirname "$0")/../../.." && pwd)"
DEMO_DIR="$(dirname "$0")"

echo "项目根目录: $PROJECT_ROOT"
echo "演示目录: $DEMO_DIR"

# 进入演示目录
cd "$DEMO_DIR"

# 创建输出目录
mkdir -p output

echo ""
echo "🔨 使用Maven编译项目..."
if mvn clean compile -q; then
    echo "✅ Maven编译成功"
else
    echo "❌ Maven编译失败"
    exit 1
fi

echo ""
echo "🚀 运行报表生成器..."
if mvn exec:java -q -Dexec.mainClass="net.sf.jasperreports.samples.saleshierarchy.SalesHierarchyReportRunner"; then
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