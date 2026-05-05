# Java API Multi-Version Viewer 设计说明书

## 1. 项目概述

Java API Multi-Version Viewer 是一款基于 JavaFX 的桌面应用，用于离线浏览 Java 8、11、17、21 官方 API 文档。用户可按版本切换、按包浏览、关键词搜索类名，并通过内嵌 WebView 直接加载 Oracle 官方文档页面查看详情。

## 2. 架构设计

采用 MVC 分层架构，各层职责明确：

- **视图层（View）**：FXML 定义布局，CSS 控制主题样式，支持亮色/暗色切换
- **控制层（Controller）**：`MainController` 处理用户交互、搜索防抖、收藏管理
- **服务层（Service）**：`ApiService` 封装业务逻辑，协调解析器与数据访问
- **数据层（DAO）**：`ClassDao`、`MethodDao`、`FieldDao`、`FavoriteDao` 通过 `DatabaseManager` 单连接访问 SQLite
- **搜索层（Search）**：`SearchEngine` 实现多维度评分排序，支持精确匹配、前缀匹配、驼峰缩写、子序列模糊匹配

## 3. 核心模块

### 3.1 数据索引

`ApiIndexParser` 从 Oracle 官方 `element-list` 和 `type-search-index.js` 文件提取类元数据。针对 Java 9+ 模块化文档结构，通过解析 `element-list` 构建 包名→模块名 映射，生成正确的文档 URL（含模块前缀）。索引数据批量写入 SQLite，采用 `INSERT OR IGNORE` 避免重复。

### 3.2 搜索引擎

搜索评分算法综合以下因素：
- **相关性**：精确匹配(100) > 前缀匹配(90) > 包含匹配(70) > 驼峰匹配(80) > 子序列匹配(30)
- **包权重**：`java.lang`(1.15) > `java.util`(1.12) > 核心包(1.08) > 普通(1.0) > `jdk.`(0.90) > `com.sun.`(0.80)
- **弃用惩罚**：已弃用类得分乘以 0.5

搜索结果按评分降序排列，限制返回前 100 条。输入防抖间隔 300ms。

### 3.3 数据库

SQLite 单文件存储，路径 `~/.java-api-viewer/api_index.db`。`DatabaseManager` 采用单连接复用 + WAL 模式提升并发读性能。表包括 `packages`、`classes`、`methods`、`fields`、`favorites`、`search_history`，均建立复合索引优化查询。

### 3.4 文档展示

`WebView` 直接加载 Oracle 官方文档 URL，避免自行解析 HTML 的复杂性。URL 由 `JavaVersion.getApiBaseUrl()` + `ApiClass.getRelativeUrl()` 拼接，Java 9+ 版本自动添加模块前缀。

## 4. 关键设计决策

| 决策 | 选择 | 理由 |
|------|------|------|
| 数据源 | 官方 JS 索引文件 | HTML 结构易变，JS 索引数据结构稳定 |
| 文档渲染 | WebView 加载官方页面 | 官方文档完整权威，自行渲染信息不全 |
| 搜索实现 | 内存评分排序 | 数据量可控（单版本约 6000 类），内存搜索灵活高效 |
| 数据库连接 | 单连接复用 | SQLite 单写者模型，单连接避免锁竞争 |
| 缓存策略 | 版本级全量缓存 | 切换版本时重新加载，同版本内复用缓存 |
