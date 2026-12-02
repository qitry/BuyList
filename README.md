# 购物清单（BuyList）

一个轻量、离线可用的 Android 购物清单小工具。纯 Java + XML 布局实现，数据全部保存在本机 SQLite，付款截图保存在应用私有目录，不联网、不申请任何敏感权限。

## 功能

- **清单**：新建 / 编辑 / 删除购物清单，可写名称与备注；新建时默认用「2026年12月02日 周三 下午」格式的时间命名；按「全部 / 进行中 / 已完成 / 已放弃」筛选。
- **物品**：每个清单内添加要买的东西，记录名称、数量、备注；可编辑、删除。
- **付款截图**：通过系统文件选择器一次选择多张图片，复制进应用私有目录保存；缩略图网格展示，点击可全屏查看、可删除。清单级截图即可，不强制关联某一条物品。
- **状态**：清单与每个物品都可以**单独**标记「已完成 / 已放弃」，并可填写可选原因；也支持恢复为进行中。清单卡片会显示 `已完成 / 总数` 的进度。
- **外观**：低饱和度配色、圆角卡片、矢量图标与空状态插画，支持系统深色模式。

## 安装

项目由 GitHub Actions 云端编译，本地无需 Android SDK。

1. 打开仓库的 **Actions → 构建 APK**，进入最近一次成功的运行，下载 `BuyList-debug` 产物，解压得到 `app-debug.apk`。
2. 或打 `v*` 标签（如 `v1.0.0`），工作流会自动创建 **Release** 并附带可直接安装的 APK。
3. 把 APK 传到 Android 8.0 及以上设备，允许「安装未知来源应用」后安装即可。

> Debug 版使用 Android 默认的 debug 签名，仅供个人使用；正式发布需换成自己的签名密钥。

## 本地构建（可选）

需要 JDK 17 与 Android SDK（platform 35 / build-tools 35）：

```bash
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

## 结构

```
app/src/main/
├── java/com/qitry/buylist/
│   ├── data/    DbHelper / Repository / 实体类 / Status
│   ├── util/    图片存储与异步加载、日期与状态工具、正方形缩略图容器
│   └── ui/      MainActivity、ListDetailActivity、ReceiptViewerActivity、Dialogs、StatusUi
└── res/
    ├── layout/  纯 XML 布局
    ├── drawable/ 矢量图标、圆角背景与空状态插画
    ├── mipmap-anydpi-v26/ 自适应应用图标
    └── values/   颜色、主题、尺寸、字符串
```

## 技术选型

| 项 | 选择 |
| --- | --- |
| 语言 | Java 17 |
| 界面 | 原生 View + XML 布局（不使用 Compose） |
| 数据库 | SQLite（SQLiteOpenHelper，外键 + 事务） |
| 图片 | SAF `OpenMultipleDocuments` 选图，复制到 `files/receipts/`，采样加载 |
| 构建 | Gradle 8.9 + AGP 8.7.3，GitHub Actions 云端出包 |

## 第三方资源

- 应用图标图形来自 [Material Symbols](https://fonts.google.com/icons) 的 `shopping_bag`（Rounded，filled），由 Google 提供，遵循 [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)。
