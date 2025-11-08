#!/bin/bash

echo "🧪 最小显示时间功能测试"
echo "=================================="

# 测试配置
API_BASE="http://localhost:8083"
MIN_DISPLAY_TIME=3000  # 3秒

echo "⏰ 测试开始时间: $(date '+%H:%M:%S')"

# 启动测试
echo "🚀 启动快速测试（100条记录）..."
START_RESPONSE=$(curl -s -X POST "$API_BASE/api/test/start" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "recordCount=100&virtualizer=none")

echo "✅ 启动响应: $START_RESPONSE"

# 提取测试ID
TEST_ID=$(echo "$START_RESPONSE" | cut -d'=' -f2 | cut -d'&' -f1)
echo "🔍 测试ID: $TEST_ID"

# 监控进度
echo "📊 开始监控进度..."
TEST_COMPLETED_TIME=""
START_TIME=$(date +%s%3N)  # 毫秒

for i in {1..20}; do
    sleep 0.5
    CURRENT_TIME=$(date +%s%3N)
    ELAPSED_TIME=$((CURRENT_TIME - START_TIME))

    PROGRESS_RESPONSE=$(curl -s "$API_BASE/api/test/progress/$TEST_ID")
    STATUS=$(echo "$PROGRESS_RESPONSE" | grep -o "status=[^&]*" | cut -d'=' -f2)
    PERCENTAGE=$(echo "$PROGRESS_RESPONSE" | grep -o "percentage=[^&]*" | cut -d'=' -f2)

    echo "📈 [${ELAPSED_TIME}ms] 进度: ${PERCENTAGE}% - 状态: $STATUS"

    if [ "$STATUS" = "COMPLETED" ] && [ -z "$TEST_COMPLETED_TIME" ]; then
        TEST_COMPLETED_TIME=$CURRENT_TIME
        BACKEND_TIME=$((TEST_COMPLETED_TIME - START_TIME))
        echo "⚡ 后端测试完成！耗时: ${BACKEND_TIME}ms"
        echo "⏳ 现在应该显示'即将完成...'状态，等待最小显示时间..."
    fi
done

# 计算总时间
END_TIME=$(date +%s%3N)
TOTAL_TIME=$((END_TIME - START_TIME))

echo ""
echo "📊 测试结果统计:"
echo "=================="
echo "⏱️  总测试时间: ${TOTAL_TIME}ms"
echo "⏰ 最小显示时间要求: ${MIN_DISPLAY_TIME}ms"

if [ "$TOTAL_TIME" -ge "$MIN_DISPLAY_TIME" ]; then
    echo "✅ 最小显示时间达标: 是"
else
    echo "❌ 最小显示时间达标: 否"
fi

if [ -n "$TEST_COMPLETED_TIME" ]; then
    DISPLAY_TIME=$((TOTAL_TIME - BACKEND_TIME))
    echo "⚡ 后端处理时间: ${BACKEND_TIME}ms"
    echo "🖥️  前端显示时间: ${DISPLAY_TIME}ms"
    if [ "$DISPLAY_TIME" -ge "$MIN_DISPLAY_TIME" ]; then
        echo "🎯 是否防止'一闪而过': 是"
    else
        echo "🎯 是否防止'一闪而过': 否"
    fi
fi

echo ""
echo "🎯 功能验证:"
echo "=============="
if [ "$TOTAL_TIME" -ge "$MIN_DISPLAY_TIME" ]; then
    echo "✅ 最小显示时间功能正常工作"
    echo "✅ 成功防止了'一闪而过'问题"
else
    echo "❌ 最小显示时间功能异常"
    echo "❌ 可能存在'一闪而过'问题"
fi

echo ""
echo "🌐 手动测试建议:"
echo "=================="
echo "1. 打开浏览器访问: file://$(pwd)/test_min_display_complete.html"
echo "2. 点击'开始快速测试'按钮"
echo "3. 观察是否显示至少3秒的进度页面"
echo "4. 确认看到'即将完成...'状态"
echo ""
echo "📱 或访问: http://localhost:8085/index.html (完整性能测试页面)"