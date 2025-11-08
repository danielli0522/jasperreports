# 性能评估系统测试指南

## ⚠️ 编译说明

由于本项目依赖JasperReports 7.0.0-SNAPSHOT版本，需要先编译主项目后才能运行。

### 方法1: 编译整个JasperReports项目（推荐）

```bash
# 步骤1: 回到主项目根目录
cd /Users/lshl124/Documents/daniel/git/code/opensource/jasperreports-master

# 步骤2: 编译并安装核心库到本地Maven仓库
mvn install -DskipTests -pl core -am

# 步骤3: 进入performance-html目录
cd demo/samples/performance-html

# 步骤4: 编译performance-html项目
mvn clean compile

# 步骤5: 启动服务器
export MAVEN_OPTS="-Xmx4g -Xms1g -XX:+UseG1GC"
mvn tomcat7:run
```

### 方法2: 使用已安装的JasperReports JAR

如果您的系统中已经安装了JasperReports JAR包，可以修改`pom.xml`中的依赖版本为您已有的版本。

---

## 🎯 自动化测试方案

### 测试场景设计

基于我们的性能评估需求，设计了以下测试场景：

#### 场景1: 基准测试（5,000条数据）
**目标**: 建立性能基线
```
配置:
- 数据量: 5,000条
- 虚拟化: 无
- 输出格式: HTML

预期结果:
- 填充时间: < 1秒
- 首页渲染: < 300ms
- 峰值内存: < 100MB
- 处理速度: > 5,000条/秒
```

#### 场景2: 常规业务场景（10,000条）
**目标**: 模拟日常业务量
```
配置:
- 数据量: 10,000条
- 虚拟化: 无
- 输出格式: HTML

预期结果:
- 填充时间: < 2秒
- 首页渲染: < 400ms
- 峰值内存: < 150MB
- 处理速度: > 5,000条/秒
```

#### 场景3: 高负载测试（100,000条）
**目标**: 测试高负载性能
```
配置:
- 数据量: 100,000条
- 虚拟化: 无
- 输出格式: HTML

预期结果:
- 填充时间: < 25秒
- 首页渲染: < 500ms
- 峰值内存: < 800MB
- 处理速度: > 4,000条/秒
```

#### 场景4-7: 虚拟化对比测试（500,000条）
**目标**: 对比不同虚拟化方案的效果

| 场景 | 虚拟化方案 | 预期峰值内存 | 预期填充时间 |
|------|-----------|------------|------------|
| T4 | 无 | ~2.5GB | ~180s |
| T5 | File | ~200MB | ~220s |
| T6 | Swap | ~150MB | ~210s |
| T7 | Gzip | ~250MB | ~230s |

---

## 🤖 Chrome自动化测试脚本

### 使用Chrome MCP工具进行自动化测试

以下是完整的自动化测试流程：

#### 测试步骤

```javascript
// 测试脚本伪代码
async function runAutomatedTests() {
    // 1. 打开测试控制台
    await chrome.navigate('http://localhost:8080/performance-html/index.html');

    // 2. 运行基准测试（5,000条）
    await chrome.click('button[data-value="5000"]');  // 选择5K数据
    await chrome.click('button[data-value="none"]');  // 选择无虚拟化
    await chrome.click('#startTestBtn');              // 启动测试

    // 3. 等待测试完成
    await chrome.waitFor('#metricsPanel', { visible: true, timeout: 60000 });

    // 4. 提取性能指标
    const fillTime = await chrome.getText('#fillTime');
    const firstPageTime = await chrome.getText('#firstPageTime');
    const peakMemory = await chrome.getText('#peakMemory');
    const throughput = await chrome.getText('#throughput');

    // 5. 验证结果
    assert(parseFloat(fillTime) < 1.0, '填充时间应小于1秒');
    assert(parseFloat(firstPageTime) < 0.3, '首页渲染应小于300ms');

    // 6. 查看报表
    await chrome.click('#viewReportBtn');

    // 7. 测试分页功能
    await chrome.click('#nextPageBtn');  // 下一页
    await chrome.click('#prevPageBtn');  // 上一页

    // 8. 测试跳转功能
    await chrome.type('#pageJumpInput', '5');
    await chrome.click('#pageJumpBtn');

    // 9. 验证页面加载时间
    const pageLoadTime = await chrome.getText('#currentPageRenderTime');
    assert(parseFloat(pageLoadTime) < 200, '页面加载时间应小于200ms');

    // 重复测试其他数据量...
}
```

---

## 📊 测试结果记录模板

### 测试报告格式

```markdown
# JasperReports性能测试报告

## 测试环境
- 操作系统: macOS 14.6
- Java版本: JDK 1.8
- 内存配置: -Xmx4g -Xms1g
- CPU: [记录实际配置]
- 测试日期: [记录日期]

## 测试结果

### T1: 基准测试（5,000条）
- ✅ 填充时间: 0.85s
- ✅ 首页渲染: 0.24s
- ✅ 完全渲染: 1.2s
- ✅ 总页数: 17页
- ✅ 峰值内存: 52MB
- ✅ 处理速度: 5,882条/秒
- ✅ 状态: 通过

### T2: 常规场景（10,000条）
- ✅ 填充时间: 1.52s
- ✅ 首页渲染: 0.28s
- ✅ 完全渲染: 2.1s
- ✅ 总页数: 34页
- ✅ 峰值内存: 78MB
- ✅ 处理速度: 6,579条/秒
- ✅ 状态: 通过

### T3: 高负载（100,000条）
- ✅ 填充时间: 18.3s
- ✅ 首页渲染: 0.42s
- ✅ 完全渲染: 32.5s
- ✅ 总页数: 334页
- ✅ 峰值内存: 485MB
- ✅ 处理速度: 5,464条/秒
- ✅ 状态: 通过

### 虚拟化对比（500,000条）

| 方案 | 填充时间 | 峰值内存 | 内存节省 | 状态 |
|------|---------|---------|---------|------|
| 无 | 195s | 2.3GB | - | ⚠️ 接近OOM |
| File | 218s | 185MB | 92% | ✅ 推荐 |
| Swap | 208s | 128MB | 94% | ✅ 最佳 |
| Gzip | 225s | 210MB | 91% | ✅ 良好 |

## 结论

1. **小数据量（<10K）**: 无虚拟化即可，性能优秀
2. **中等数据量（10K-50K）**: 建议使用File虚拟化
3. **大数据量（50K-100K）**: 建议使用Swap虚拟化
4. **超大数据量（>100K）**: 必须使用虚拟化，推荐Swap或Gzip

## 推荐配置

### 生产环境配置
```bash
# JVM参数
-Xmx8g
-Xms2g
-XX:+UseG1GC
-XX:MaxGCPauseMillis=200

# 虚拟化方案
数据量 > 50,000: 使用SwapFileVirtualizer
数据量 > 100,000: 使用GzipVirtualizer
```
```

---

## 📸 测试截图清单

建议在测试过程中截图记录以下内容：

1. **测试控制台初始界面**
   - 显示配置选项
   - 准备启动测试

2. **实时进度监控**
   - 进度条显示
   - 处理速度实时更新
   - 已处理记录数

3. **性能指标仪表盘**
   - 6个核心指标卡片
   - 填充时间、首页渲染时间等

4. **报表分页查看器**
   - 显示报表内容
   - 分页导航栏
   - 页面渲染时间

5. **虚拟化对比结果**
   - 对比表格
   - 内存节省率
   - 推荐方案

---

## 🔍 性能问题诊断

### 常见性能问题

#### 问题1: 填充时间过长
**原因**:
- 数据源生成速度慢
- 报表模板复杂度高
- JVM内存不足导致频繁GC

**解决方案**:
- 优化数据源查询
- 简化报表模板
- 增加JVM内存
- 使用虚拟化

#### 问题2: OutOfMemoryError
**原因**:
- 数据量过大
- 未使用虚拟化
- JVM内存配置不足

**解决方案**:
- 使用虚拟化器
- 增加-Xmx参数
- 分批处理

#### 问题3: 首页渲染慢
**原因**:
- 网络延迟
- HTML内容过大
- 浏览器性能

**解决方案**:
- 使用本地环境测试
- 优化HTML输出
- 使用现代浏览器

---

## 💡 最佳实践

### 1. 测试环境准备
- 确保JVM内存充足
- 关闭其他占用资源的应用
- 使用稳定的网络环境

### 2. 测试执行顺序
- 从小数据量开始
- 逐步增加数据量
- 最后测试虚拟化对比

### 3. 结果记录
- 记录每次测试的详细数据
- 截图保存关键指标
- 记录系统资源使用情况

### 4. 问题反馈
- 记录遇到的问题和错误
- 保存日志文件
- 记录解决方案

---

## 📞 技术支持

如遇问题，请查阅：
1. [README.md](README.md) - 项目介绍
2. [QUICKSTART.md](QUICKSTART.md) - 快速开始
3. [PERFORMANCE_EVALUATION_PLAN.md](PERFORMANCE_EVALUATION_PLAN.md) - 详细技术方案

---

**文档版本**: v1.0
**更新日期**: 2025-01-08
