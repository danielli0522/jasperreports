# JasperReports 交叉报表 Web 浏览器

一个现代化的Web浏览器，用于查看和浏览JasperReports交叉报表。

## 功能特性

### ✨ 核心功能
- 📊 **报表列表**: 自动发现和显示所有已编译的报表
- 🔍 **搜索过滤**: 快速搜索报表名称
- 📄 **分页浏览**: 流畅的页面导航体验
- 💾 **智能缓存**: 自动缓存已生成的报表，提升性能
- 🎨 **现代UI**: 美观的渐变色背景和响应式设计

### 🎯 导航功能
- ⏮ **首页/末页**: 快速跳转到第一页或最后一页
- ◀▶ **上一页/下一页**: 逐页浏览
- 🔢 **页码跳转**: 输入页码直接跳转
- ⌨️ **键盘快捷键**:
  - `← →` 左右箭头键翻页
  - `Home` 跳转首页
  - `End` 跳转末页
  - `H` 返回报表列表

### 🛠 高级功能
- 🔄 **刷新缓存**: 清除缓存重新生成报表
- 🚀 **性能优化**: 报表填充时间显示（调试模式）
- ❌ **友好错误**: 清晰的错误提示和恢复建议
- 📱 **响应式设计**: 支持各种屏幕尺寸

## 快速开始

### 前置要求
- Java 8 或更高版本
- Maven 3.x
- HSQLDB 数据库（用于示例数据）

### 启动步骤

#### 1. 启动数据库（新终端窗口）
```bash
cd demo/hsqldb
mvn -q exec:java
```

#### 2. 启动 Web 服务器
```bash
cd demo/samples/crosstabs
./start-web-viewer.sh
```

或者使用自定义参数：
```bash
# 指定端口
./start-web-viewer.sh --port 9090

# 开启调试模式
./start-web-viewer.sh --debug

# 组合使用
./start-web-viewer.sh --port 9090 --debug
```

#### 3. 访问浏览器
打开浏览器访问: http://localhost:8080/

## 使用Maven直接运行

如果不想使用启动脚本，也可以直接使用Maven命令：

```bash
# 编译项目
mvn clean compile

# 运行服务器（默认端口8080）
mvn exec:java -Dexec.mainClass="CrosstabServer"

# 指定端口
mvn exec:java -Dexec.mainClass="CrosstabServer" -Dexec.args="--port 9090"

# 开启调试模式
mvn exec:java -Dexec.mainClass="CrosstabServer" -Dexec.args="--debug"
```

## 命令行参数

| 参数 | 说明 | 示例 |
|------|------|------|
| `--port <端口号>` | 指定服务器端口 | `--port 9090` |
| `--debug` | 开启调试模式，显示详细日志和错误堆栈 | `--debug` |
| `--help` | 显示帮助信息 | `--help` |

## 界面说明

### 首页（报表列表）
- 显示所有可用的报表
- 搜索框可以按名称过滤报表
- 点击报表名称进入查看模式
- 底部显示缓存状态和清除选项

### 报表查看页
- **顶部工具栏**: 返回列表、报表名称、刷新按钮
- **导航栏**: 首页、上一页、页码跳转、下一页、末页
- **报表内容**: 当前页面的HTML渲染内容
- **底部导航栏**: 重复导航控件方便操作

## 技术架构

### 后端
- **Web服务器**: Java HttpServer (JDK内置)
- **报表引擎**: JasperReports
- **HTML导出**: HtmlExporter with embedded images
- **数据库**: HSQLDB (文件模式)

### 前端
- **纯HTML/CSS/JavaScript**: 无框架依赖
- **响应式设计**: 支持移动端和桌面端
- **现代UI**: 渐变背景、阴影、过渡动画

### 缓存机制
- 使用 `ConcurrentHashMap` 存储已填充的报表
- 首次访问时生成并缓存
- 后续访问直接从缓存读取
- 支持手动清除缓存

## 故障排查

### 问题：端口被占用
```
Address already in use
```
**解决方案**: 使用不同的端口
```bash
./start-web-viewer.sh --port 9090
```

### 问题：报表未找到
```
未找到报表文件
```
**解决方案**:
1. 确认报表JRXML文件在 `reports/` 目录
2. 运行 `mvn clean compile` 重新编译

### 问题：数据库连接失败
```
填充或导出报表时发生错误
```
**解决方案**:
1. 确认HSQLDB服务器已启动
2. 检查数据库文件路径: `demo/hsqldb/test`

### 问题：Maven未找到
```
command not found: mvn
```
**解决方案**: 设置Maven环境变量
```bash
export PATH="/path/to/maven/bin:$PATH"
```

## 开发说明

### 添加新报表
1. 将 `.jrxml` 文件放入 `reports/` 目录
2. 运行 `mvn clean compile`
3. 刷新浏览器，新报表将自动出现在列表中

### 修改样式
编辑 `CrosstabServer.java` 中的 `getCommonStyles()` 方法来自定义CSS样式。

### 扩展功能
- **添加导出功能**: 在 `ViewHandler` 中添加PDF/Excel导出
- **用户认证**: 添加 `AuthHandler` 实现登录验证
- **报表参数**: 支持动态参数输入
- **多数据源**: 支持不同的数据库连接

## 性能优化建议

1. **缓存管理**: 对于大型报表，考虑实现LRU缓存策略
2. **异步生成**: 使用 `AsyncJasperPrintAccessor` 实现异步报表生成
3. **分页加载**: 实现按需加载页面内容
4. **压缩传输**: 添加Gzip压缩支持

## 许可证

遵循 JasperReports 的 LGPL v3 许可证。

## 反馈和贡献

如有问题或建议，请提交到项目的 issue tracker。

---

**享受使用 JasperReports 交叉报表 Web 浏览器！** 📊✨
