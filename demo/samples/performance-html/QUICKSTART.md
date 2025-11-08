# 快速开始指南

## 5分钟快速运行

### 步骤1: 进入项目目录
```bash
cd /Users/lshl124/Documents/daniel/git/code/opensource/jasperreports-master/demo/samples/performance-html
```

### 步骤2: 编译项目
```bash
mvn clean compile
```

**预期输出**:
```
[INFO] BUILD SUCCESS
[INFO] Compiling JRXML reports...
```

### 步骤3: 启动服务
```bash
# 设置JVM参数
export MAVEN_OPTS="-Xmx4g -Xms1g -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

# 启动Tomcat
mvn tomcat7:run
```

**预期输出**:
```
[INFO] Running war on http://localhost:8080/performance-html
```

### 步骤4: 打开浏览器
```
http://localhost:8080/performance-html/performance-dashboard.html
```

### 步骤5: 运行第一个测试

1. **选择数据量**: 点击 `[5,000]` 按钮
2. **选择虚拟化**: 保持默认 `[无]`
3. **启动测试**: 点击 `[启动测试]` 按钮
4. **观察进度**:
   - 进度条会实时更新
   - 查看"已处理记录数"和"处理速度"
5. **查看结果**:
   - 测试完成后自动显示性能指标
   - 点击 `[查看生成的报表]` 查看分页报表

**预期时间**: ~1秒

---

## 运行完整测试套件

### 测试1: 小规模测试（5,000条）
```
数据量: 5,000
虚拟化: 无
预期时间: <1秒
预期峰值内存: ~50MB
```

### 测试2: 中规模测试（10,000条）
```
数据量: 10,000
虚拟化: 无
预期时间: ~1.5秒
预期峰值内存: ~80MB
```

### 测试3: 大规模测试（100,000条）
```
数据量: 100,000
虚拟化: 无
预期时间: ~18秒
预期峰值内存: ~500MB
```

### 测试4: 超大规模 + File虚拟化（500,000条）
```
数据量: 500,000
虚拟化: File
预期时间: ~220秒（约3.7分钟）
预期峰值内存: ~150MB
```

---

## 查看分页报表

测试完成后：

1. 点击 `[查看生成的报表]` 按钮
2. 新窗口打开报表查看器
3. 使用分页导航:
   - `[首页]` - 跳转到第一页
   - `[上一页]` - 上一页
   - `[下一页]` - 下一页
   - `[尾页]` - 跳转到最后一页
   - `跳转: [___] [GO]` - 输入页码跳转

**性能指标显示**:
- 首页渲染时间（第一次加载）
- 当前页渲染时间（每次翻页）

---

## 对比虚拟化方案

### 目标: 对比50万数据下的不同虚拟化方案

**步骤**:

1. **测试无虚拟化**:
   ```
   数据量: 500,000
   虚拟化: 无
   → 观察峰值内存（可能OOM）
   ```

2. **测试File虚拟化**:
   ```
   数据量: 500,000
   虚拟化: File
   → 观察内存节省效果
   ```

3. **测试Swap虚拟化**:
   ```
   数据量: 500,000
   虚拟化: Swap
   → 对比File方案
   ```

4. **测试Gzip虚拟化**:
   ```
   数据量: 500,000
   虚拟化: Gzip
   → 对比所有方案
   ```

5. **查看对比表**:
   - 切换到 `[虚拟化对比]` 标签
   - 查看内存节省率
   - 查看推荐度

---

## 命令行编译和测试

### 仅编译不运行
```bash
mvn clean compile
```

### 打包WAR文件
```bash
mvn clean package

# 生成文件位置:
# target/performance-html.war
```

### 部署到外部Tomcat
```bash
# 1. 打包
mvn clean package

# 2. 复制到Tomcat
cp target/performance-html.war $TOMCAT_HOME/webapps/

# 3. 启动Tomcat
$TOMCAT_HOME/bin/startup.sh

# 4. 访问
http://localhost:8080/performance-html/performance-dashboard.html
```

---

## 调整JVM参数

### 小数据量测试（<10K）
```bash
export MAVEN_OPTS="-Xmx1g -Xms512m -XX:+UseG1GC"
mvn tomcat7:run
```

### 中等数据量测试（10K-100K）
```bash
export MAVEN_OPTS="-Xmx4g -Xms1g -XX:+UseG1GC -XX:MaxGCPauseMillis=200"
mvn tomcat7:run
```

### 大数据量测试（100K-500K）
```bash
export MAVEN_OPTS="-Xmx8g -Xms2g -XX:+UseG1GC -XX:MaxGCPauseMillis=200"
mvn tomcat7:run
```

### 超大数据量测试（>500K）
```bash
export MAVEN_OPTS="-Xmx16g -Xms4g -XX:+UseG1GC -XX:MaxGCPauseMillis=500 -XX:G1HeapRegionSize=32m"
mvn tomcat7:run
```

---

## 故障排查

### 问题1: 编译失败
```
[ERROR] Failed to execute goal org.apache.maven.plugins:maven-compiler-plugin
```

**解决方案**:
```bash
# 检查Java版本
java -version
# 应该是 1.8+

# 清理并重新编译
mvn clean
mvn compile
```

### 问题2: 启动失败
```
[ERROR] Address already in use
```

**解决方案**:
```bash
# 检查端口占用
lsof -i :8080

# 杀死占用进程
kill -9 <PID>

# 或使用其他端口
mvn tomcat7:run -Dmaven.tomcat.port=8081
```

### 问题3: OutOfMemoryError
```
java.lang.OutOfMemoryError: Java heap space
```

**解决方案**:
```bash
# 增加内存
export MAVEN_OPTS="-Xmx8g -Xms2g -XX:+UseG1GC"
mvn tomcat7:run

# 或使用虚拟化方案
# 在Web界面选择: File / Swap / Gzip
```

### 问题4: 报表模板未找到
```
找不到报表模板: /reports/OrderDetailReport.jasper
```

**解决方案**:
```bash
# 确保JRXML已编译
mvn clean compile

# 检查编译结果
ls -l target/classes/reports/OrderDetailReport.jasper
```

### 问题5: 浏览器访问404
```
HTTP 404 - Not Found
```

**解决方案**:
```
确认URL正确:
http://localhost:8080/performance-html/performance-dashboard.html

检查Tomcat是否启动成功:
curl http://localhost:8080/performance-html/

查看Tomcat日志:
tail -f $TOMCAT_HOME/logs/catalina.out
```

---

## 性能调优建议

### 1. GC调优
```bash
# 使用G1 GC（推荐）
-XX:+UseG1GC
-XX:MaxGCPauseMillis=200

# 或使用ZGC（Java 11+）
-XX:+UseZGC
```

### 2. 线程池调优
在 `pom.xml` 中调整Tomcat配置:
```xml
<configuration>
    <maxThreads>200</maxThreads>
    <minSpareThreads>25</minSpareThreads>
</configuration>
```

### 3. 虚拟化器选择

| 数据量 | 推荐方案 | 原因 |
|--------|---------|------|
| <10K | 无虚拟化 | 性能最佳 |
| 10K-50K | File | 平衡性能和内存 |
| 50K-100K | Swap | 减少文件IO |
| >100K | Gzip | 最小内存占用 |

---

## 下一步

1. ✅ 阅读 [README.md](README.md) 了解项目详情
2. ✅ 阅读 [PERFORMANCE_EVALUATION_PLAN.md](PERFORMANCE_EVALUATION_PLAN.md) 了解技术细节
3. ✅ 运行基准测试并记录结果
4. ✅ 对比不同虚拟化方案
5. ✅ 根据测试结果优化生产配置

---

## 技术支持

遇到问题？
1. 查看 README.md 的常见问题章节
2. 查看详细技术方案文档
3. 检查JasperReports官方文档
