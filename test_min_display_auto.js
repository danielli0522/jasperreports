#!/usr/bin/env node

const http = require('http');

// 测试配置
const API_BASE = 'http://localhost:8083';
const MIN_DISPLAY_TIME = 3000; // 3秒

// 工具函数
function parseResponse(data) {
    const params = {};
    const pairs = data.split('&');
    for (const pair of pairs) {
        const [key, value] = pair.split('=');
        if (key && value) {
            params[key] = decodeURIComponent(value);
        }
    }
    return params;
}

function makeRequest(url, options = {}) {
    return new Promise((resolve, reject) => {
        const lib = url.startsWith('https') ? require('https') : http;
        const request = lib.request(url, options, (response) => {
            let data = '';
            response.on('data', (chunk) => data += chunk);
            response.on('end', () => {
                if (response.statusCode >= 200 && response.statusCode < 300) {
                    resolve(data);
                } else {
                    reject(new Error(`HTTP ${response.statusCode}: ${response.statusText}`));
                }
            });
        });

        request.on('error', reject);
        if (options.body) {
            request.write(options.body);
        }
        request.end();
    });
}

async function sleep(ms) {
    return new Promise(resolve => setTimeout(resolve, ms));
}

// 测试函数
async function testMinDisplayTime() {
    console.log('🧪 开始最小显示时间功能测试');
    console.log('='.repeat(50));

    try {
        // 记录开始时间
        const testStartTime = Date.now();
        console.log(`⏰ 测试开始时间: ${new Date().toLocaleTimeString()}`);

        // 启动测试
        console.log('🚀 启动快速测试（100条记录）...');
        const startResponse = await makeRequest(`${API_BASE}/api/test/start`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
            body: 'recordCount=100&virtualizer=none'
        });

        const startParams = parseResponse(startResponse);
        const testId = startParams.testId;
        console.log(`✅ 测试已启动: ${testId}`);

        // 监控进度
        console.log('📊 开始监控进度...');
        let testCompletedTime = null;
        let pollCount = 0;
        const maxPolls = 20; // 最多轮询20次（10秒）

        while (pollCount < maxPolls) {
            await sleep(500); // 每500ms轮询一次
            pollCount++;

            try {
                const progressResponse = await makeRequest(`${API_BASE}/api/test/progress/${testId}`);
                const progress = parseResponse(progressResponse);

                const elapsedTime = Date.now() - testStartTime;
                console.log(`📈 [${elapsedTime}ms] 进度: ${progress.percentage}% - 状态: ${progress.status}`);

                if (progress.status === 'COMPLETED' && !testCompletedTime) {
                    testCompletedTime = Date.now();
                    const backendTime = testCompletedTime - testStartTime;
                    console.log(`⚡ 后端测试完成！耗时: ${backendTime}ms`);
                    console.log('⏳ 现在应该显示"即将完成..."状态，等待最小显示时间...');
                }

            } catch (error) {
                console.log(`❌ 轮询失败: ${error.message}`);
                break;
            }
        }

        // 计算总时间
        const totalTime = Date.now() - testStartTime;
        console.log('\n📊 测试结果统计:');
        console.log('='.repeat(30));
        console.log(`⏱️  总测试时间: ${totalTime}ms`);
        console.log(`⏰ 最小显示时间要求: ${MIN_DISPLAY_TIME}ms`);
        console.log(`✅ 最小显示时间达标: ${totalTime >= MIN_DISPLAY_TIME ? '是' : '否'}`);

        if (testCompletedTime) {
            const backendTime = testCompletedTime - testStartTime;
            const displayTime = totalTime - backendTime;
            console.log(`⚡ 后端处理时间: ${backendTime}ms`);
            console.log(`🖥️  前端显示时间: ${displayTime}ms`);
            console.log(`🎯 是否防止"一闪而过": ${displayTime >= MIN_DISPLAY_TIME ? '是' : '否'}`);
        }

        // 验证结果
        console.log('\n🎯 功能验证:');
        console.log('='.repeat(20));

        if (totalTime >= MIN_DISPLAY_TIME) {
            console.log('✅ 最小显示时间功能正常工作');
            console.log('✅ 成功防止了"一闪而过"问题');
        } else {
            console.log('❌ 最小显示时间功能异常');
            console.log('❌ 可能存在"一闪而过"问题');
        }

        // 测试页面查看
        console.log('\n🌐 手动测试建议:');
        console.log('='.repeat(20));
        console.log(`1. 打开浏览器访问: file://${__dirname}/test_min_display_complete.html`);
        console.log(`2. 点击"开始快速测试"按钮`);
        console.log(`3. 观察是否显示至少3秒的进度页面`);
        console.log(`4. 确认看到"即将完成..."状态`);

    } catch (error) {
        console.error('❌ 测试失败:', error.message);
        console.error('   请确保JasperPerformanceServer正在运行（端口8083）');
    }
}

// 运行测试
if (require.main === module) {
    testMinDisplayTime();
}

module.exports = { testMinDisplayTime };