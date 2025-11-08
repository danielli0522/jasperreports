#!/bin/bash

# JasperReports 性能测试自动化验证脚本
# 使用 curl 测试 REST API 功能

BASE_URL="http://localhost:8080/performance-html"
API_URL="$BASE_URL/api/test"

echo "================================================"
echo "JasperReports 性能测试 - 自动化验证"
echo "================================================"
echo ""

# 测试 1: 小规模测试（5,000 条记录，无虚拟化）
echo "测试 1: 小规模测试（5,000 条记录）"
echo "--------------------------------------------"

# 启动测试
echo "► 启动测试..."
RESPONSE=$(curl -s -X POST -H "Content-Type: application/json" \
  -d '{"recordCount":5000,"virtualizer":"none"}' \
  "$API_URL/start")

echo "响应: $RESPONSE"

# 提取 testId
TEST_ID=$(echo $RESPONSE | grep -o '"testId":"[^"]*"' | cut -d'"' -f4)

if [ -z "$TEST_ID" ]; then
    echo "✗ 测试启动失败！"
    exit 1
fi

echo "✓ 测试已启动，Test ID: $TEST_ID"
echo ""

# 监控进度
echo "► 监控测试进度..."
for i in {1..30}; do
    sleep 2
    PROGRESS=$(curl -s "$API_URL/progress/$TEST_ID")

    STATUS=$(echo $PROGRESS | grep -o '"status":"[^"]*"' | cut -d'"' -f4)
    PERCENTAGE=$(echo $PROGRESS | grep -o '"percentage":[0-9.]*' | cut -d':' -f2)

    echo "  [$i] 状态: $STATUS | 进度: $PERCENTAGE%"

    # 检查是否完成或失败
    if [ "$STATUS" = "COMPLETED" ]; then
        echo "✓ 测试完成！"
        break
    elif [ "$STATUS" = "FAILED" ]; then
        echo "✗ 测试失败！"
        echo "完整响应: $PROGRESS"
        exit 1
    fi
done

echo ""

# 获取测试结果
echo "► 获取测试结果..."
RESULTS=$(curl -s "$API_URL/results/$TEST_ID")

echo "完整结果:"
echo "$RESULTS" | python3 -m json.tool 2>/dev/null || echo "$RESULTS"

echo ""
echo "================================================"
echo "测试验证完成"
echo "================================================"

# 提取关键指标
FILL_TIME=$(echo $RESULTS | grep -o '"fillTime":[0-9]*' | cut -d':' -f2)
TOTAL_PAGES=$(echo $RESULTS | grep -o '"totalPages":[0-9]*' | cut -d':' -f2)
RECORDS_PER_SEC=$(echo $RESULTS | grep -o '"recordsPerSecond":[0-9.]*' | cut -d':' -f2)

echo ""
echo "关键性能指标:"
echo "  • 填充时间: ${FILL_TIME}ms"
echo "  • 生成页数: $TOTAL_PAGES"
echo "  • 处理速度: ${RECORDS_PER_SEC} 记录/秒"
echo ""

# 性能评估
if [ ! -z "$FILL_TIME" ] && [ "$FILL_TIME" -lt 3000 ]; then
    echo "✓ 性能测试通过！（填充时间 < 3秒）"
    exit 0
else
    echo "⚠ 性能需要优化（填充时间 > 3秒）"
    exit 0
fi
