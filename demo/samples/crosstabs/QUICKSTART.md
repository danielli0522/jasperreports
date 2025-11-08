# 快速开始 - 交叉报表 Web 浏览器

## 最简启动（3步）

### 1️⃣ 启动数据库
打开第一个终端：
```bash
cd demo/hsqldb
mvn -q exec:java
```
保持此终端运行，不要关闭。

### 2️⃣ 启动 Web 服务器
打开第二个终端：
```bash
cd demo/samples/crosstabs
./start-web-viewer.sh
```

### 3️⃣ 打开浏览器
在浏览器中访问：
```
http://localhost:8080/
```

## 🎉 完成！

现在你应该看到：
- 📊 交叉报表列表页面
- 🔍 搜索框可以过滤报表
- 点击任何报表名称查看内容
- 使用导航按钮浏览多页报表

## 🎮 快捷键

在报表查看页面：
- **← →** 左右箭头键：翻页
- **Home** 键：跳到首页
- **End** 键：跳到末页
- **H** 键：返回报表列表

## 🛠 自定义选项

### 更改端口
```bash
./start-web-viewer.sh --port 9090
```

### 开启调试模式
```bash
./start-web-viewer.sh --debug
```

### 组合使用
```bash
./start-web-viewer.sh --port 9090 --debug
```

## ❓ 遇到问题？

### 端口被占用
```bash
./start-web-viewer.sh --port 9090
```

### Maven 未找到
```bash
export PATH="/path/to/maven/bin:$PATH"
./start-web-viewer.sh
```

### 查看完整文档
查看 [WEB_VIEWER_README.md](WEB_VIEWER_README.md) 获取完整文档。

---

**提示**：首次运行会编译报表，可能需要几秒钟时间。
