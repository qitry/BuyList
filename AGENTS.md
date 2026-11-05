# BuyList 项目上下文

记录本项目的架构与关键约定，修改代码时请同步维护本文档。

## 定位

Android 原生「购物清单」小工具：清单 → 物品条目 → 付款截图，三层数据；清单与条目各自带状态。

## 关键决策

- **语言 / UI**：Java + 纯 XML 布局 + `findViewById`，不使用 Compose、不使用 viewBinding、不使用 Room / 数据绑定。理由：用户明确要求「界面直接用 xml」，并尽量降低构建链复杂度。
- **数据持久化**：SQLite（`DbHelper` + `Repository`），三张表：
  - `lists`：title、note、status(ACTIVE/DONE/ABANDONED)、status_reason、created_at、updated_at
  - `items`：list_id、name、quantity(TEXT，支持「2斤」这类自由文本)、note、status(PENDING/DONE/ABANDONED)、status_reason、created_at、updated_at
  - `receipts`：list_id、path(私有目录文件名)、created_at；开启外键级联删除
  - 状态常量定义在 `data/Status.java`，不要在各处散落字符串字面量。
- **付款截图**：用 `ActivityResultContracts.OpenMultipleDocuments` 选图（无需存储权限），`ReceiptStorage` 把 Uri 复制为 `files/receipts/<uuid>.jpg`。清单删除时由 `Repository` 返回文件路径，Activity 负责删除物理文件；数据库不存绝对路径，只存文件名，避免应用迁移后失效。
- **状态语义**：清单与条目状态相互独立，标记清单状态不会自动改写条目状态（用户要求「单独打上」）。原因对所有状态都可选填写。
- **图片加载**：自写 `ImageLoader`（线程池 + 采样 + 主线程回调），不引入 Glide/Coil，减少依赖。
- **构建方式**：本地**不安装 Android SDK**（容器内只有 JDK 21 与 Debian 版 aapt2）。代码推到 GitHub 后由 `.github/workflows/build.yml`（ubuntu-latest + JDK 17 + `assembleDebug`）产出 debug APK 并上传 artifact；打 `v*` tag 时自动发 Release。
- **仓库**：`https://github.com/qitry/BuyList`，通过 `gh` CLI 创建。

## 设计约定

- 低饱和度纯色配色，圆角 16dp 卡片，矢量图标与 SVG 风格空状态插画，不使用高饱和渐变、尽量不用 Emoji。
- 深浅色通过 `values/` 与 `values-night/` 的 colors + bool 资源实现，主题只有一份 `themes.xml`。
- 文案集中在 `res/values/strings.xml`，不硬编码中文到 Java / 布局。

## 常用命令

```bash
gh repo create qitry/BuyList --public --source=. --push   # 首次推送并触发 CI
gh run list --repo qitry/BuyList                          # 查看构建
gh run download <run-id> --repo qitry/BuyList -D apk      # 取回 APK
```
