# BuyList 项目上下文

Android 原生「购物清单」小工具：清单 → 物品条目 → 付款截图，三层数据；清单与条目状态相互独立。修改代码时同步维护本文件。

## 架构与约定

- **Java + 纯 XML + findViewById**：不使用 Compose、viewBinding、Room、数据绑定。用户明确要求界面直接用 XML。
- **包结构**：`data/`（DbHelper / Repository / 实体 / Status）、`ui/`（3 个 Activity + Dialogs / StatusUi）、`util/`（AppExecutors / ImageLoader / ReceiptStorage / DateUtils / SquareFrameLayout）。RecyclerView Adapter 是 Activity 的私有内部类，没有独立 Adapter 文件；README 的结构图以实际代码为准。
- **线程**：`Repository` 全部同步执行，调用方必须用 `AppExecutors.disk(...)` 读写，再 `AppExecutors.main(...)` 回 UI；回主线程后检查 `isFinishing() || isDestroyed()`。写操作完成后统一重新加载数据。
- **数据**：SQLite v1，三张表。`lists(status ACTIVE/DONE/ABANDONED)`、`items(status PENDING/DONE/ABANDONED, quantity TEXT)`、`receipts(list_id, file_name, created_at)`；外键级联删除。改表结构必须同时提升 `DbHelper.DB_VERSION` 并补 `onUpgrade`（当前为空）。
- **状态语义**：清单与条目状态互不联动；原因对所有状态都可选。常量只在 `data/Status.java`，不要散落字符串字面量。条目展示顺序为 待购买 → 已完成 → 已放弃。
- **付款截图**：SAF `OpenMultipleDocuments` 选图，复制到 `files/receipts/<uuid>.img`（不是 .jpg），数据库只存 `file_name`；`ReceiptStorage.getFile` 会拒绝 `/`、`\`、`..`。删除清单或截图时 Repository 只删数据库记录并返回文件名，Activity 负责调用 `ReceiptStorage.delete` 删除物理文件。
- **图片加载**：自写 `ImageLoader`（线程池 + 采样 + tag 防复用错位），不引入 Glide / Coil。
- **构建**：本地容器没有 JDK 和 Android SDK（只有 Debian 版 aapt / aapt2），无法运行 `./gradlew`，不要尝试本地编译。CI `.github/workflows/build.yml` 使用 JDK 17 + SDK 35 执行 `./gradlew assembleDebug --stacktrace`，产物为 `app/build/outputs/apk/debug/app-debug.apk`；push / PR 到 `main` 触发，打 `v*` tag 自动发 Release。项目无测试套件，以 CI 构建成功作为验证。
- **应用配置**：`minSdk 26`、`compileSdk / targetSdk 35`、Java 17；包名 `com.qitry.buylist`，单模块 `app`。
- **仓库**：`git@github.com:qitry/BuyList.git`，用 `gh` 查看构建、取回 APK。

## 设计约定

- 低饱和度纯色（墨绿 / 米色），16dp 圆角卡片，矢量图标与 SVG 风格空状态插画；不使用高饱和渐变，尽量不用 Emoji。
- 深浅色只靠 `values/` 与 `values-night/` 的 `colors.xml` + bool（`is_dark`、`window_light_status_bar`），没有 night 主题文件。
- 所有中文文案放进 `res/values/strings.xml`，Java 与布局不硬编码。
- **视觉 tokens**：页面水平边距 16dp；卡片内边距 16dp；区块间距 24dp；卡片间距 12dp；图标 24dp（行内 18dp）；触摸目标不小于 48dp；卡片 16dp 圆角、输入框/按钮 12dp 圆角、胶囊 999dp。尺寸统一放 `dimens.xml`。
- **主界面新建按钮**：`activity_main.xml` 根布局是 `FrameLayout`，按钮为右下角悬浮胶囊（高 56dp、圆角 28dp、6dp 阴影），列表底部留 96dp，不要改回底部占位布局。
- **默认清单标题**：新建清单时 `Dialogs.editList` 调用 `DateUtils.defaultListTitle` 预填，格式 `yyyy年MM月dd日 周x 时段`；时段为 05–11 上午、12–13 中午、14–17 下午、其余晚上。编辑已有清单不覆盖标题。
- **应用图标**：`ic_launcher_foreground.xml` 使用 Material Symbols Rounded `shopping_bag` filled（Apache 2.0），图形缩在 108dp 画布中央；`ic_launcher_monochrome.xml` 单独提供单色层，不要在 monochrome 层复用彩色前景。
- **危险操作**：删除类确认框调用 `Dialogs.confirm(..., true, ...)`，确认按钮使用 `@color/danger`。
- **截图网格**：`item_receipt.xml` 用 `SquareFrameLayout` 保持正方形，RecyclerView 左右 padding 12dp + item margin 4dp 对齐 16dp 页面边距。

## 常用命令

```bash
gh run list --repo qitry/BuyList
gh run watch <run-id> --repo qitry/BuyList
gh run download <run-id> --repo qitry/BuyList -D apk
```
