# Java API Viewer

多版本 Java API 文档浏览器，支持 Java 8 / 11 / 17 / 21 官方 API 在线浏览与离线索引搜索。

## 功能特性

- 多版本切换：Java 8、11、17、21 一键切换
- 包浏览：树形结构浏览所有包及子包
- 智能搜索：精确匹配 > 前缀匹配 > 驼峰缩写 > 模糊子序列，核心包加权排序
- 类详情：WebView 直接加载 Oracle 官方文档页面
- 收藏管理：收藏常用类，快速访问
- 主题切换：亮色 / 暗色主题
- 字体调节：增大 / 缩小文档字体

## 技术栈

| 组件 | 技术 |
|------|------|
| UI 框架 | JavaFX 17 |
| 数据库 | SQLite (sqlite-jdbc) |
| 构建工具 | Maven |
| JDK | 17+ |

## 环境要求

- **JDK 17** 或更高版本（必须）
- **Maven 3.6+**（或使用 IntelliJ IDEA 内置 Maven）
- **网络连接**（首次使用需下载 API 索引）

## 快速开始

### 1. 拉取代码

```bash
git clone <repository-url> java-api-viewer
cd java-api-viewer
```

### 2. 编译构建

```bash
mvn clean package -DskipTests
```

构建成功后会在 `target/` 目录下生成 `java-api-viewer-1.0.0.jar`。

### 3. 运行

#### 方式一：Maven 运行（推荐开发时使用）

```bash
mvn javafx:run
```

#### 方式二：run.bat 脚本运行

> **注意**：运行前请修改 `run.bat` 中的路径配置为本机实际路径。

需要修改的配置项：

```bat
set JAVA_HOME=<你的JDK17安装路径>
set MAVEN_HOME=<你的Maven安装路径>
```

修改完成后双击 `run.bat` 或在命令行执行：

```bash
run.bat
```

脚本会自动检查 JAR 是否存在，不存在则先执行 Maven 构建。

#### 方式三：手动命令行运行

```bash
set JAVA_HOME=<JDK17路径>
set M2_REPO=%USERPROFILE%\.m2\repository
set JAVAFX_VERSION=17.0.8

set MODULE_PATH=%M2_REPO%\org\openjfx\javafx-controls\%JAVAFX_VERSION%\javafx-controls-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-controls\%JAVAFX_VERSION%\javafx-controls-%JAVAFX_VERSION%-win.jar;%M2_REPO%\org\openjfx\javafx-fxml\%JAVAFX_VERSION%\javafx-fxml-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-fxml\%JAVAFX_VERSION%\javafx-fxml-%JAVAFX_VERSION%-win.jar;%M2_REPO%\org\openjfx\javafx-web\%JAVAFX_VERSION%\javafx-web-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-web\%JAVAFX_VERSION%\javafx-web-%JAVAFX_VERSION%-win.jar;%M2_REPO%\org\openjfx\javafx-graphics\%JAVAFX_VERSION%\javafx-graphics-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-graphics\%JAVAFX_VERSION%\javafx-graphics-%JAVAFX_VERSION%-win.jar;%M2_REPO%\org\openjfx\javafx-base\%JAVAFX_VERSION%\javafx-base-%JAVAFX_VERSION%.jar;%M2_REPO%\org\openjfx\javafx-base\%JAVAFX_VERSION%\javafx-base-%JAVAFX_VERSION%-win.jar

"%JAVA_HOME%\bin\java.exe" --module-path "%MODULE_PATH%" --add-modules javafx.controls,javafx.fxml,javafx.web,javafx.media -cp target\java-api-viewer-1.0.0.jar com.javaapi.viewer.Main
```

## 使用说明

1. 启动后选择 Java 版本（默认 Java 21）
2. 首次使用会提示下载 API 索引，点击 **OK** 开始索引
3. 索引完成后，左侧浏览包结构，中间查看类列表，右侧查看类详情
4. 使用搜索框或 **Ctrl+K** 快速搜索类名

### 快捷键

| 快捷键 | 功能 |
|--------|------|
| Ctrl+K | 聚焦搜索框 |
| Enter | 执行搜索 |
| Escape | 清空搜索 |

## 项目结构

```
src/main/java/com/javaapi/viewer/
├── Main.java                    # 程序入口
├── app/
│   └── JavaApiViewerApp.java    # JavaFX Application 启动类
├── controller/
│   ├── MainController.java      # 主界面控制器
│   └── ProgressStage.java       # 索引进度对话框
├── db/
│   ├── ClassDao.java            # 类数据访问
│   ├── DatabaseManager.java     # 数据库连接管理
│   └── FavoriteDao.java         # 收藏数据访问
├── model/
│   ├── ApiClass.java            # API 类模型
│   ├── ApiPackage.java          # API 包模型
│   ├── FavoriteItem.java        # 收藏项模型
│   ├── JavaVersion.java         # Java 版本枚举
│   └── SearchResult.java        # 搜索结果模型
├── parser/
│   └── ApiIndexParser.java      # API 索引解析器
├── search/
│   └── SearchEngine.java        # 多维度评分搜索引擎
└── service/
    └── ApiService.java          # 业务逻辑服务层

src/main/resources/
├── css/
│   ├── light-theme.css          # 亮色主题
│   └── dark-theme.css           # 暗色主题
└── fxml/
    └── main.fxml                # 主界面布局
```

## 数据存储

API 索引和收藏数据存储在用户主目录下：

```
~/.java-api-viewer/api_index.db
```

如需重建索引，可通过菜单 **Menu → Refresh Index** 重新下载。

## 常见问题

### Q: 启动报错 "Error: JavaFX runtime components are missing"

JavaFX 未作为 JDK 的一部分提供，需通过 `--module-path` 和 `--add-modules` 参数指定。请使用 `mvn javafx:run` 或 `run.bat` 启动，不要直接 `java -jar`。

### Q: run.bat 和 mvn javafx:run 运行结果不一致

确保 `run.bat` 使用 `-cp` + 主类方式启动（而非 `-jar`），且 `pom.xml` 中 shade 插件已排除 `org.openjfx:*`。当前版本已修复此问题。

### Q: Java 8 内容无法显示

Java 8 的文档结构与 Java 9+ 不同（使用 `package-list` 而非 `element-list`），当前版本已兼容处理。

### Q: 索引下载失败

请检查网络连接，确保能访问 `docs.oracle.com`。索引数据从 Oracle 官方文档站点实时抓取。

## License

Copyright (c) 2026 cloud_code. All rights reserved.
