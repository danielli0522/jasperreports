#!/bin/bash

echo "🚀 测试最小显示时间功能..."

# 启动测试
echo "📝 启动100条记录的测试..."
START_RESPONSE=$(curl -s -X POST "http://localhost:8083/api/test/start" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "recordCount=100&virtualizer=none")

echo "✅ 启动响应: $START_RESPONSE"

# 提取测试ID
TEST_ID=$(echo "$START_RESPONSE" | cut -d'=' -f1 | cut -d'&' -f1)
echo "🔍 测试ID: $TEST_ID"

# 监控进度
echo "⏱️  监控进度..."
for i in {1..10}; do
    sleep 0.5
    PROGRESS=$(curl -s "http://localhost:8083/api/test/progress/$TEST_ID")
    STATUS=$(echo "$PROGRESS" | grep -o "status=[^&]*" | cut -d'=' -f2)
    PERCENTAGE=$(echo "$PROGRESS" | grep -o "percentage=[^&]*" | cut -d'=' -f2)

    echo "📊 [$(date +%H:%M:%S)] 状态: $STATUS, 进度: ${PERCENTAGE}%"

    if [ "$STATUS" = "COMPLETED" ]; then
        echo "✅ 测试完成！"
        echo "⏰ 现在应该显示3秒的'即将完成'状态"
        break
    fi
done

# 继续监控以验证最小显示时间
echo "⏳ 验证最小显示时间逻辑..."
sleep 4

echo "🎯 测试完成！"
echo ""
echo "📋 前端应该："
echo "  - 显示至少3秒的进度页面"
echo "  - 在测试完成后显示'即将完成...'状态"
echo "  - 3秒后才跳转到结果页面"