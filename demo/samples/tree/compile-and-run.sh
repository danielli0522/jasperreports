#!/bin/bash

# 树状报表编译和运行脚本
# 自动编译Java代码并生成报表

echo "==========================================="
echo "  JasperReports 树状报表编译和运行脚本"
echo "==========================================="
echo ""

# 设置颜色输出
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# 检查是否在正确的目录
if [ ! -d "src" ] || [ ! -d "reports" ]; then
    echo -e "${RED}错误: 请在 tree-report-samples 目录下运行此脚本${NC}"
    exit 1
fi

# 设置CLASSPATH - 使用项目根目录的jar包
JASPER_HOME="../.."
CLASSPATH=".:src"

# 添加核心库
if [ -f "$JASPER_HOME/dist/jasperreports-7.0.3.jar" ]; then
    CLASSPATH="$CLASSPATH:$JASPER_HOME/dist/jasperreports-7.0.3.jar"
else
    echo -e "${YELLOW}警告: 未找到 jasperreports-7.0.3.jar, 尝试使用 target 目录${NC}"
    CLASSPATH="$CLASSPATH:$JASPER_HOME/core/target/classes"
fi

# 添加依赖库
for jar in $JASPER_HOME/lib/*.jar; do
    CLASSPATH="$CLASSPATH:$jar"
done

# 添加扩展库（Excel导出需要）
for jar in $JASPER_HOME/ext/*/target/*.jar; do
    CLASSPATH="$CLASSPATH:$jar"
done

echo "步骤 1/3: 编译Java源代码..."
javac -cp "$CLASSPATH" -d . src/*.java

if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Java代码编译成功${NC}"
else
    echo -e "${RED}✗ Java代码编译失败${NC}"
    exit 1
fi

echo ""
echo "步骤 2/3: 运行报表生成器..."
java -cp "$CLASSPATH" TreeReportRunner

if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ 报表生成成功${NC}"
else
    echo -e "${RED}✗ 报表生成失败${NC}"
    exit 1
fi

echo ""
echo "步骤 3/3: 清理编译文件..."
rm -f *.class

echo ""
echo -e "${GREEN}==========================================="
echo "  完成! 所有报表已生成"
echo "===========================================${NC}"
echo ""
echo "生成的报表文件:"
echo "  • output/TreeReport.pdf       - PDF报表（含书签树）"
echo "  • output/TreeReportExcel.xlsx - Excel报表（含行分组）"
echo "  • output/TreeReport.html      - HTML报表"
echo ""
echo "打开报表:"
if [[ "$OSTYPE" == "darwin"* ]]; then
    echo "  macOS: open output/TreeReport.pdf"
elif [[ "$OSTYPE" == "linux-gnu"* ]]; then
    echo "  Linux: xdg-open output/TreeReport.pdf"
else
    echo "  Windows: start output\\TreeReport.pdf"
fi
echo ""
