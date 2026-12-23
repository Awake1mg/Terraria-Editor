<div align="center">
  <img src="docs/screenshots/app-icon.png" width="132" alt="Terraria Editor 图标">
  <h1>Terraria Editor</h1>
  <p><strong>给 Android 的 Terraria 玩家存档编辑器</strong><br>本地处理 · 完全离线 · 支持 PC v329 / Android v326</p>
  <p><code>版本 0.1</code> · <code>Android 8.0+</code> · <code>无 INTERNET 权限</code></p>
</div>

Terraria Editor 用来读取和修改 Terraria 玩家存档 `.plr`。它把玩家名、难度、生命与魔力、背包、装备预设、外观、四类存储、玩家增益和旅途能力放在同一套清楚的界面里；所有修改先进入内存，确认保存后才写回文件。

不是存档修改器那种“改完直接覆盖”的黑盒：载入、修改、写回前后都会进行数据校验。物品名录、物品贴图、增益图标与增益名称均随 APK 离线提供，没有账号，不联网，没有广告或统计。

> [!WARNING]
> 修改存档前请先备份原始 `.plr`，并关闭 Terraria。Terraria Editor 不会自动创建备份，覆盖保存也不可撤销。

## 特色

- **真正离线**：应用没有 `INTERNET`、存储或媒体运行时权限。页面、脚本、图标、物品与增益贴图全部来自本地资源；只有点击“关于”里的 GitHub 图标时会调用系统浏览器打开仓库。
- **字节级校验，不静默丢字段**：载入时验证解析 → 重新序列化 → 重新加密与原始明/密文逐字节一致；写回前再验证，写回后回读。出生点、献祭、临时物品、未识别末尾字节等都会保留。
- **覆盖完整**：概览、背包（主背包 / 钱币 / 弹药）、3 套装备预设、10 槽染料、功能装备与染料、外观颜色、猪猪存钱罐 / 保险箱 / 守护熔炉 / 虚空袋、44 个增益槽位、9 项旅途能力。
- **数据是真实游戏数据**：6170 件物品、98 个修饰词的中文名录，6157 张物品贴图；329 个增益带中文名、描述和图标；永久强化图标也使用游戏内对应物品贴图（如恶魔之心、活力水晶、矿车升级包）。
- **好用的物品选择**：可按中文名或 ID 搜索物品；修饰词改用完整可滚动列表，不再死记数字；物品收藏用坠落之星标记；空槽、收藏、当前预设一目了然。
- **TR Save Editor 风格增益页**：44 个槽位以图标卡片展示；点空槽直接打开 329 项的全增益列表，搜索或按 ID / 名称排序，选中后立即生效，默认 30 分钟；点已生效槽位可修改时间、ID 或清空。
- **安全而克制的保存**：只保留右上角的“保存”和“另存为”。覆盖原档前二次确认；未保存修改可撤销；直接返回会提示放弃。
- **手机与平板自适应**：JS 在启动、渲染、resize、orientationchange 时检测 `innerWidth`，写入 `<html data-layout="phone|tablet|wide" data-viewport-width>`；≤480 CSS px 时标签自动排成 4+3 两行、存储分类 2×2、增益槽位 2 列，顶栏与卡片边距收紧。
- **亮色/暗色主题**：跟随系统、浅色、深色可切换。

## 功能一览

| 页面 | 可以编辑的内容 |
| --- | --- |
| **概览** | 玩家名、角色难度、队伍；当前/最大生命（1–500）与魔力（0–200）；11 项永久强化及“回满状态 / 全部开启”。 |
| **背包** | 主背包 50 格、钱币 4 格、弹药 4 格；物品 ID、堆叠、修饰词、收藏；中文名称 / ID 搜索。 |
| **装备** | 预设 1、2、3；每套 20 格生效装备 + 社交栏、10 格染料、功能装备与功能染料（宠物、照明、矿车、坐骑、抓钩及对应染料）。 |
| **外观** | 发型、发色染料、皮肤变体、隐藏杂项位掩码、10 个隐藏饰品外观开关、七组颜色（色块或 `#RRGGBB`）。 |
| **存储** | 猪猪存钱罐、保险箱、守护熔炉、虚空袋，各 40 格；保留收藏标记和完整槽位结构。 |
| **增益** | 44 个槽位；显示增益图标、中文名称、剩余时间；搜索 329 项并即时添加（默认 30 分钟），可编辑秒数或清空。 |
| **更多** | 6 个旅途布尔能力 + 时间流速 / 难度 / 生成速率三个浮点能力；存档版本、修订号、字节数、SHA-256 校验值等只读信息。 |

## 界面预览

| 平板 · 概览 | 小屏 · 概览 |
| --- | --- |
| ![概览](docs/screenshots/editor-overview.png) | ![小屏概览](docs/screenshots/phone-overview.png) |
| **增益** | **存储** |
| ![增益](docs/screenshots/phone-buffs.png) | ![存储](docs/screenshots/phone-storage.png) |

小屏实测设备：vivo V2509A，Android 16，1216×2640 @560dpi（347×696 CSS px）。同一份代码在平板上使用原有宽屏布局，不维护两套 UI。

## 安装

当前版本为 **0.1**（versionName `0.1`，versionCode `3`）。

1. 从 [Releases](https://github.com/Awake1mg/Terraria-Editor/releases) 或 [`dist/TerrariaEditor-0.1.apk`](dist/TerrariaEditor-0.1.apk) 获取 APK。
2. 在 Android 8.0+ 设备上安装 **Terraria Editor**（包名 `com.awake1mg.terrariaeditor`）。
3. 自动读取游戏目录需要 Shizuku 已安装并运行；也可以选择手动目录 / 直接选择一个 `.plr` 文件。

### 使用

1. 备份原始 `.plr`，关闭 Terraria。
2. 打开应用，授予读取方式并选择一个有效玩家存档。
3. 在七个标签页中修改；所有内容先保存在内存。
4. 右上角 **保存** 覆盖当前文件（需要二次确认）；**另存为** 写到新文件。保存后应用会重新读取并校验。
5. 未保存退出会询问是否放弃；撤销未保存修改使用顶栏的撤销按钮。

### 访问存档的方式

- **Shizuku（推荐，Android 11+ 读取游戏目录）**：用户授权后由 Shizuku 以 shell 身份读取 `Android/data/com.and.games505.Terraria/Players`。
- **手动目录**：通过系统文件夹选择器授权一个目录。
- **单文件**：通过系统文件选择器直接打开一个 `.plr`；不会接触其他文件。

应用只接受固定的游戏目录、用户通过系统选择器明确授权的目录 / 文档，以及合法的文件名。JavaScript 不能传入任意 shell 命令或路径。

## 安全与兼容性

- 支持 Terraria **1.4.6 玩家文件 v326（Android）** 与 **v329（PC）**，二者均为 AES-128-CBC/PKCS#7 加密外壳，自动处理尾随零。
- 仅支持 `.plr` 玩家文件；**不显示、不解析、不编辑** `.wld` 世界文件、`.map`、TShok 或其他模组格式。
- 修改难度、队伍、永久强化只改变角色字段，不会转换世界，也不保证游戏成就或联机状态同步。
- 物品 / 修饰词名录、增益名称及格式资料来自 TEdit（MS-PL）；物品贴图为 Terraria Wiki 的 CC BY-NC-SA 4.0 资源；详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 与 [LICENSES/](LICENSES/)。
- Terraria 是 Re-Logic 的商标与作品。**Terraria Editor 是非官方社区工具，与 Re-Logic 没有关联，也未获其认可或授权。**

## 构建

不需要 Gradle 或联网安装依赖。需要：

- JDK 17 或更高（本机使用 JDK 25 验证）
- Android SDK：`platforms;android-35`、`build-tools;35.0.0`
- PowerShell 5.1+（Windows）

```powershell
$env:ANDROID_SDK_ROOT = 'C:\Android\Sdk'   # 或留空，在仓库父目录的 .tools/android-sdk 中自动发现
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1 -VersionName 0.1 -VersionCode 3
```

输出：`dist/TerrariaEditor-0.1.apk`。`build.ps1` 默认也使用 0.1 / 3。脚本会编译资源与 Java、Dex、打包 assets、zipalign、签名，并用 `apksigner verify` 校验；`build.ps1` 需要 UTF-8 BOM。

本地签名使用被 `.gitignore` 排除的 `.signing/terrariaeditor-local.jks`（仅供本地开发，不要用于应用商店发布）。正式分发可设置 `TERRARIA_EDITOR_KEYSTORE`、`TERRARIA_EDITOR_KS_PASS`、`TERRARIA_EDITOR_KEY_PASS`、`TERRARIA_EDITOR_KEY_ALIAS`。

核心往返测试：

```powershell
javac -encoding UTF-8 -d build\core-classes (Get-ChildItem app\src\com\terrariaeditor\core,tests\com\terrariaeditor\core -Recurse -Filter *.java).FullName
java -Dfile.encoding=UTF-8 -cp build\core-classes com.terrariaeditor.core.CoreRoundTrip "C:\path\Awake1mg.plr"
# 可选第二个真机 v326 参数
java -Dfile.encoding=UTF-8 -cp build\core-classes com.terrariaeditor.core.CoreRoundTrip "C:\path\Awake1mg.plr" "C:\path\q.plr"
```

## 工程结构

```
app/
  assets/       界面脚本、样式、物品/增益目录与离线贴图
  res/          启动图标与 Android 资源
  src/          EditorBridge（存档读写）、MainActivity 与 core 解析/序列化代码
docs/           截图与开发测试记录
tools/          图标生成、名录生成、Wiki 贴图抓取脚本
branding/       启动图标背景源图
build.ps1       Windows 无 Gradle 构建脚本
```

开发过程与逐项真机验证记录见 [docs/TESTING.md](docs/TESTING.md)；变更见 [CHANGELOG.md](CHANGELOG.md)。

## 贡献

欢迎在 [GitHub Issues](https://github.com/Awake1mg/Terraria-Editor/issues) 报告问题、提出建议，或提交针对存档格式与界面的 Pull Request。提交文件挂载或存档格式相关改动时，请附带样本（先移除个人信息）和验证结果。

## 许可与致谢

- 项目自身源码：**MIT**，见 [LICENSE](LICENSE)。
- 物品 / 修饰词名录与增益数据：TEdit（MS-PL）及其贡献者。
- 物品与增益贴图、移动版软盘保存图标、向导占位图：Terraria Wiki / Terraria 游戏资源的公开缓存；许可与逐条来源见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
- Shizuku API（MIT）及其贡献者。
- Lucide 图标（ISC）与 Lucide 贡献者；完整许可见 [LICENSES/](LICENSES/)。

**Terraria Editor 是非官方项目，与 Re-Logic 没有关联，也未获其认可或授权。**
