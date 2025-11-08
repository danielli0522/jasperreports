// 测试前端逻辑的简单脚本
const http = require('http');

// 启动一个测试
function startTest() {
    return new Promise((resolve, reject) => {
        const postData = 'recordCount=100&virtualizer=none';
        const options = {
            hostname: 'localhost',
            port: 8083,
            path: '/api/test/start',
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded',
                'Content-Length': Buffer.byteLength(postData)
            }
        };

        const req = http.request(options, (res) => {
            let data = '';
            res.on('data', (chunk) => {
                data += chunk;
            });
            res.on('end', () => {
                console.log('✅ 测试启动成功:', data);
                const params = parseResponse(data);
                resolve(params.testId);
            });
        });

        req.on('error', (err) => {
            console.error('❌ 启动测试失败:', err);
            reject(err);
        });

        req.write(postData);
        req.end();
    });
}

// 获取进度
function getProgress(testId) {
    return new Promise((resolve, reject) => {
        const options = {
            hostname: 'localhost',
            port: 8083,
            path: `/api/test/progress/${testId}`,
            method: 'GET'
        };

        const req = http.request(options, (res) => {
            let data = '';
            res.on('data', (chunk) => {
                data += chunk;
            });
            res.on('end', () => {
                const progress = parseResponse(data);
                resolve(progress);
            });
        });

        req.on('error', reject);
        req.end();
    });
}

// 解析响应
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

// 模拟前端逻辑
async function simulateFrontend() {
    console.log('🚀 开始模拟前端测试...');

    try {
        // 启动测试
        const testId = await startTest();
        console.log('📝 测试ID:', testId);

        // 模拟进度轮询
        let progressCount = 0;
        const maxPolls = 10; // 最多轮询10次

        const pollInterval = setInterval(async () => {
            progressCount++;

            try {
                const progress = await getProgress(testId);
                console.log(`📊 [轮询 ${progressCount}] 状态: ${progress.status}, 进度: ${progress.percentage}%, 时间: ${progress.elapsedTime}s`);

                if (progress.status === 'COMPLETED' || progressCount >= maxPolls) {
                    clearInterval(pollInterval);
                    console.log('✅ 测试完成！');
                    console.log('📋 总页数:', progress.totalPages);
                    console.log('📄 可查看页面:', progress.availablePages);

                    // 模拟前端的最小显示时间逻辑
                    console.log('⏱️  前端应该至少显示3秒进度页面');
                }
            } catch (error) {
                console.error('❌ 获取进度失败:', error);
                clearInterval(pollInterval);
            }
        }, 500);

    } catch (error) {
        console.error('❌ 测试失败:', error);
    }
}

// 运行测试
simulateFrontend();