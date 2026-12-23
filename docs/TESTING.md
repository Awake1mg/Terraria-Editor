# 测试与实机验证记录

> 本文件保留从早期内部迭代到公开版本 0.1 的真机验证记录；早先段落的 `1.1.0` 为公开发布前的内部版本编号。当前公开版本为 **0.1**（versionCode 3）。

测试日期：2026-12-22（Asia/Hong_Kong）  
设备：Xiaomi Pad 5 Pro（M2105K81AC / elish），Android 13 / API 33，USB ADB。  
游戏：Terraria 1.4.6 Build 1764（`com.and.games505.Terraria`，versionCode 301764）。  
Shizuku：13.6.0（`moe.shizuku.privileged.api`），服务以 ADB/Shell 身份运行。

## 1. 最终 Android 包

| 项目 | 结果 |
| --- | --- |
| 应用名 / 包名 | Terraria Editor / `com.awake1mg.terrariaeditor` |
| versionName / versionCode | `0.1` / `3` |
| minSdk / targetSdk / compileSdk | 26 / 34 / 35 |
| 大小 | **3,305,760 字节** |
| SHA-256 | `083cbc99b343b920764d38ade321f61e25c6107c7717f29b8d867185acbaec2a` |
| 签名 | v2、v3 验证通过；证书与 1.0.0 同一个本地开发证书（SHA-256 `2c0a06f47a78f660e56b6e00d505777dc934dd8aee53f81891d5a28b723b5c04`） |
| 权限 | 仅 `moe.shizuku.manager.permission.API_V23`；无 INTERNET、无存储/媒体运行时权限 |
| 包内资源 | classes.dex（含 Shizuku API/provider/AIDL）、离线页面/脚本、catalog.js、sprites.js、6157 张 `spr_*.png|gif`、AndroidManifest 中 ShizukuProvider |

APK 位置：`dist/TerrariaEditor-0.1.apk`。本地签名密钥位于 `.signing/`（被 `.gitignore` 排除，不随源码发布）。

## 2. 核心自动测试

入口：`tests/com/terrariaeditor/core/CoreRoundTrip.java`。无第三方测试框架。

命令：

```powershell
javac -encoding UTF-8 -d build\core-classes (Get-ChildItem app\src\com\terrariaeditor\core,tests\com\terrariaeditor\core -Recurse -Filter *.java).FullName
java -Dfile.encoding=UTF-8 -cp build\core-classes com.terrariaeditor.core.CoreRoundTrip "C:\...\Awake1mg.plr" ".tmp\device-q.plr"
```

结果：**PASS: 148 checks, including full-field round-trip and validation.**

覆盖：

- PC v329 `Awake1mg.plr`（4000 字节，3840 密文 + 160 零）：全字段解析/合成/往返、125 项基础上扩展到全部字段分支。
- 真机 Android v326 `q.plr`（4000 字节，**3824 密文 + 176 零**；明文 3822，PKCS#7 填充 10 字节）：
  版本 326、姓名 `q`、生命 100、发型 98、无 trailer；未修改导出等于原有效密文前缀 3824 字节，
  原始 176 个尾随零与输入完全一致。
- 合成 v326 样本：Edit → preview → decrypt/parse → revision+1 → markSaved → reset，通过。
- 损坏密文仍被拒绝（没有 raw fallback 接受坏填充）；版本 328 被拒绝；尾随零块正确规范化。
- 移动版真实样本的结构与 v329 相同直到 dialogues；q 的明文末尾在 dialogues 后结束，没有额外的 18 字节字段。

## 3. Android 实机流程

以下均通过 USB ADB + WebView DevTools（CDP，读取真实 DOM/native state）与系统截图验证。

### 3.1 安装、Shizuku 授权与真实游戏目录

- `adb install -r --no-incremental dist/TerrariaEditor-1.1.0.apk` 成功；重装后进程能稳定启动。
- 首次自动扫描触发 Shizuku 的 `RequestPermissionActivity`，显示“要允许 Terraria Editor 使用 Shizuku 吗？”，
  点击“始终允许”后应用状态为 `Shizuku 已授权 · ADB / Shell`（UID 非 root）。
- 主页只列出 `q`（`经典　q.plr`），路径显示 `/sdcard/Android/data/com.and.games505.Terraria · Shizuku`；
  `Players/q.plr.bak` 与 `Worlds/*.wld` **没有出现**。随后用 Shizuku 扫描真实目录，只有这一个可编辑玩家存档。
- 空状态截图与“分析原因”弹窗在授权前/无目录时可见；授权后返回列表。

### 3.2 v326 编辑、星标、另存与覆盖（Shizuku）

- 打开 `q.plr`：`version=326`、`versionLabel=Terraria 1.4.6 移动版`、`formatLabel=AES-128-CBC · PKCS#7`、
  `inputBytes=4000`、`canonicalBytes=3824`、`plainBytes=3822`、`trailingZeroBytes=176`。
- 背包中前三件物品（铜短剑、铜镐、铜斧）通过本地虚拟资源源 `https://appassets.local/spr_3507.png` 等
  成功加载真实贴图（`naturalWidth=32`、0 张破图）；此前嵌套 asset 路径加载失败的问题通过
  顶层 `spr_<id>` 文件 + WebViewClient 的 `shouldInterceptRequest` 修复。
- 编辑物品弹窗显示真实贴图与右侧红色描边星标；点击星标切换 `aria-pressed=true`，应用修改后
  `player.inventory[0].fav=true`、`meta.dirty=true`；物品栏第一格右上角显示红色星标。
- **另存为**：点击顶栏独立的“另存为”按钮 → 文件名 `q-edited.plr` →
  通过 Shizuku 写入 `/sdcard/Android/data/com.and.games505.Terraria/Players/q-edited.plr`（3824 字节）。
  状态：`meta.fileName=q-edited.plr`、`dirty=false`、`fav=true`；`q.plr` 原哈希不变。
  拉回主机用核心重新解析：favorite=true、revision=1、版本326、PKCS7。
- **覆盖保存**：再次把收藏切回 false 并应用修改 → 点击顶栏“保存” → 二次确认“覆盖当前存档？” →
  确认。`dirty=false`、`fav=false`；拉回文件 SHA-256
  `0e6ea05ddce9be933f85ab1d1ef1fe04a79459229300e7da0799182af5c5de2f`（revision=2，favorite=false），
  与原另存版本 `3cbb8870...0149f1` 不同，证明写回了当前文件而不是创建新文件。
- 原 `q.plr` 在全部过程中保持 SHA-256
  `961ae30b85590cde223d1c7439c9ba9d1a21bcf8bf833f9e2d1232545729222f`。

### 3.3 未保存退出即恢复

- 再次打开原始 `q.plr`，收藏第一格物品并应用修改：`dirty=true`、`fav=true`。
- 点击左上角返回：出现确认“离开编辑器？……放弃并返回”；确认后自动执行撤销、关闭并重新扫描。
- 回到主页 loaded=false；重新打开 `q.plr` 后 `dirty=false`、`fav=false`（原始值），证明未保存修改被丢弃而非写回。
- 核心层的 `EditorBridge.closeFile()` 也会在会话有 dirty 时先 `resetUnsaved()`，作为 JS 流程之外的第二道保证。

### 3.4 手动模式（SAF）

- `rw_mode=manual` 后显示“尚未选择存档目录”；准备 `/sdcard/Download/TerrariaEditorTest/q.plr`（复制自原 q）。
- 应用触发 `ACTION_OPEN_DOCUMENT_TREE`（DocumentsUI PickActivity）；手工点击 Download → TerrariaEditorTest →
  “使用此文件夹” → 允许。返回后状态：
  `backend=手动选择`、`manualFolderLabel=内部存储/Download/TerrariaEditorTest`、
  `entries=[q.plr, valid=true, playerName=q, source=manual]`。
- 打开手动目录的 `q.plr`，收藏第一格并应用，点击顶栏“保存” → 确认覆盖；
  状态 `source=manual`、`dirty=false`、`fav=true`、toast “已覆盖保存 · q.plr”；
  通过 adb 拉回文件为 3824 字节、哈希 `3cbb8870...0149f1`（favorite=true，revision=1），
  证明通过 SAF 文档 URI 写回成功。
- 测试结束后切回 Shizuku 自动模式，删除临时手动目录与 `q-edited.plr`；游戏目录只剩原始 `q.plr` / `q.plr.bak`。

### 3.5 主题与设置

- 设置页浅色/深色截图已保存到 `docs/screenshots/`。切换主题（跟随系统→深色→跟随系统）时，
  `html[data-theme]`、状态栏/导航栏和 WebView 背景同步更新；跟随系统在浅色设备上得到 light。
- 修复浅色主题下概览永久强化卡片标题文字过浅的问题；最终截图 `editor-overview.png` 可读。
- 设置选项弹窗（主题/使用方式/读写模式）可打开、选中项有标记、`setSetting` 返回新状态。

### 3.6 贴图抓取与索引

- 通过 `https://terraria.wiki.gg/zh/api.php` 批量查询 6170 件物品的 `File:<英文名>.png`，
  解析到 **6157** 条 imageinfo（6136 PNG、21 GIF，原始元数据总计约 1.96 MB，下载文件 1.63 MB）。
- 13 件未命名的物品（如 `Format:C`、`ItemName.*` 内部名、部分特殊符号名）回退显示数字 ID，
  不影响编辑。索引逐条写入 `tools/wiki_sprite_index.json`（ID、Wiki 文件标题、URL、宽高）。
- Wiki API 报告许可为 CC BY-NC-SA 4.0；已加入 `LICENSES/` 与 `THIRD_PARTY_NOTICES.md`。
- 设备侧抽样验证 3 个真实槽位贴图 naturalWidth>0、`.slot-orb.has-sprite`=3、无破图；
  全部 6157 个映射键存在且 sprites.js 含 6157 项。

### 3.7 概览状态栏与生命/魔力快捷编辑

- 用户确认后的布局：编辑器顶部不再单独放难度/生命/魔力/回满按钮；这些元素全部位于“概览”页内、
  标签栏下方，`document.querySelector('.page > .editor-summary')` 命中，父元素为 page，概览布局紧随其后。
- 点击概览中的生命或魔力打开“生命与魔力”弹窗，四个输入框均带范围属性：
  `modal-vital-life`/`modal-vital-life-max`：min=1、max=500；
  `modal-vital-mana`/`modal-vital-mana-max`：min=0、max=200。
- 输入当前生命 0 → 提交被拒绝，弹窗保持、状态未变，toast 显示“当前生命必须在 1 到 500 之间。”。
- 输入 450/450/180/200 → 应用成功，`dirty=true`，`player.stats` 返回 `{life:450,lifeMax:450,mana:180,manaMax:200}`。
- 输入最小边界 1/1/0/0 → 应用成功；再输入最大边界 500/500/200/200 → 应用成功。
- 点击返回并确认放弃 → 重新打开原 q，恢复 `{life:100,lifeMax:100,mana:20,manaMax:20}`、`dirty=false`。
- 后端 `EditorBridge.updateVitals` 同步改为当前生命下限 1、上限 lifeMax；lifeMax 1–500、mana 0–200，
  同时保留“当前值不得超过上限”的校验。

### 3.8 概览精简、直接保存与药水增益

- 概览页删除“旅途能力”“物品分布”“提示卡”三块，并删除“永久强化”标题下的说明段落：
  DOM 检查 `JOURNEY MODE`、`INVENTORY MAP`、`GOOD TO KNOW`、“点击卡片即可切换”均不再出现在概览；
  `.page > .editor-summary` 保留，概览仅剩 1 张永久强化卡（标题副说明已移除，右侧显示“已启用 2 / 13 项”）。
- 顶栏动作改为两个独立按钮：`data-action="save-as"`（另存为）与
  `data-action="overwrite-save"`（保存，只覆盖）；旧的保存菜单弹窗与 `open-save-menu` 已删除。
- 点击“保存”（带未保存修改时）直接出现“覆盖当前存档？……覆盖保存”确认框；取消后不写文件。
  点击“另存为”独立进入“保存到游戏存档目录”弹窗（suggested `q-edited.plr`），未再出现两项菜单。
- 药水增益：新增 `app/assets/buffs.js`，329 条中文名称与效果；`index.html` 加载顺序为
  sprites.js → catalog.js → buffs.js → app.js。更多页标题改为“药水增益与其他效果”，
  按钮为“添加药水增益”。
- 打开“添加药水增益”：快捷下拉含 40 个常见增益（黑曜石皮、再生、敏捷、鱼鳃、铁皮……）。
  将下拉设为 5 → `#buff-id=5`、`#buff-seconds=240`、预览显示“铁皮 #5 / 防御力提高8点”。
  提交后 `dirty=true`，`player.buffs[0]={id:5,timeTicks:14400}`，toast “增益已更新”，列表显示“铁皮”。
- 取消覆盖确认 → 关闭“另存为”弹窗 → 返回时确认放弃 → 重新打开 q：
  `dirty=false`、`activeBuffs=[]`，生命/魔力回到 `100/100/20/20`；证明修改只留在内存、放弃后恢复。

### 3.9 修饰词单页列表

- 背包打开铜短剑的编辑弹窗：原 `<select id="modal-item-prefix">` 已不存在，改为只显示
  “可耻”的按钮（隐藏值仍是 13，但界面不显示编号）；点击按钮打开独立修饰词弹层。
- 最终按用户要求改为**所有分类在同一页**：`document.querySelectorAll('.prefix-tab').length=0`，
  页面内 12 个分组标题依次为 `武器 - 通用`、`武器 - 公共`、`武器 - 近战`、`武器 - 远程`、
  `武器 - 召唤`、`武器 - 法杖`、`饰品 - 防御`、`饰品 - 暴击率`、`饰品 - 伤害`、
  `饰品 - 移动速度`、`饰品 - 近战速度`、`饰品 - 魔力`。
- 单页选项数 98（97 个词缀 + “无修饰词”）：武器 14+10+17+12+13+12=78，饰品 19。
  滚动容器 `clientHeight=600`、`scrollHeight=1607`，所有分组都在同一个 `.prefix-picker-body` 中；
  当前词缀“可耻”带选中勾并显示在“武器 - 近战”组。
- 饰品分组：防御（坚硬 +1 / 守护 +2 / 装甲 +3 / 护佑 +4）、暴击率（精确 +2% / 幸运 +4%）、
  伤害（锯齿 +1% / 尖刺 +2% / 愤怒 +3% / 险恶 +4%）、移动速度、近战速度、魔力（奥秘 +20）；
  按钮显示名称和增益，不显示词缀 ID。
- 选择“护佑”后立即回填：隐藏值 65、按钮文字“护佑”、弹层关闭；重新打开弹层滚到底部时
  该项带选中勾。该测试选择未应用，关闭弹窗/弹层后 `dirty=false`、原 prefix=13。
- 模拟系统返回：`window.__handleBack()` 先关闭修饰词弹层并保留物品编辑弹窗，再次返回才关闭编辑弹窗。
- 截图：`docs/screenshots/prefix-picker-melee.png`、`prefix-picker-accessory.png`。

### 3.10 删除所有大标题下的说明

- 从渲染模板中删除全部 `.card-sub`（11 处）与页面级 `.callout`（5 处：物品栏、装备当前/预设、
  四类存储、外观的说明条），并移除物品栏右上“点击星标可收藏物品”的提示文字。
- 重装后逐一切换标签页检查：每个 `.page` 内 `.card-sub=0`、`.callout=0`；
  标题下不再出现说明段落。字段旁的范围、单位、错误提示与弹窗内的必要提示仍保留。
- 最终证据页（外观）截图显示“角色外观”标题下直接进入发型编号字段，无说明条。

### 3.11 基本身份整合入概览、删除属性页

- 删除属性页后当时标签页实测为 6 个：概览、背包、装备、外观、存储、更多（3.16 新增“增益”后最终为 7 个）；`[data-tab="stats"]` 不存在，
  `renderStats` 已从源码移除。
- 概览卡片 `.overview-profile` 顶部直接是玩家名输入（无标题/英文标签），其下为生命/魔力按钮，
  再下为角色难度四个单选与队伍下拉；无保存身份按钮。同一卡片经分隔线后接 `.editor-summary`，
  保留经典模式徽章、回满状态、全部开启。其后是永久强化卡片。
- 真机修改身份：玩家名 `q` → `测试角色`、难度 0 → 1、队伍 0 → 2，通过 change 事件自动保存后
  `player.name=测试角色`、`difficulty=1`、`team=2`、`dirty=true`，仍停留在概览页。
- 返回并确认放弃后重新打开 q：`name=q`、`difficulty=0`、`team=0`、`dirty=false`，原始存档未变。
- 截图：`docs/screenshots/editor-overview.png`（整合后的概览）。

### 3.12 概览标题与英文标签清理

- 删除基本身份区域的 `IDENTITY` 英文、图标以及“基本身份”标题；`.overview-profile` 的第一项
  现在直接是“玩家名”字段。
- 删除永久强化上方的 `PERMANENT PROGRESS` 英文及图标；保留“永久强化”标题与启用计数徽章。
- DOM 检查概览页面：`IDENTITY`、`基本身份`、`PERMANENT PROGRESS` 均不存在；
  `永久强化`、玩家名输入、生命/魔力按钮仍存在；保存身份按钮不存在。
- 截图：`docs/screenshots/editor-overview.png`（已更新为无这些标题/英文/图标的最终概览）。

### 3.13 生命/魔力移位、自动保存身份、永久强化合并与社交栏标题

- 概览 `.overview-profile` 字段顺序为：玩家名 → 生命/魔力按钮 → 角色难度 → 队伍；
  `.identity-vitals-field` 中有 2 个 `.summary-vital` 按钮；`保存身份` 按钮和表单提交按钮不存在；
  `.editor-summary` 只剩经典模式徽章、回满状态、全部开启，不含生命/魔力。
- 自动保存身份：修改玩家名并派发 change 后 `player.name` 变为 `最终测试`、`dirty=true`、toast “身份已更新”；
  依次把难度改为 1、队伍改为 2 后状态为 `name=最终测试,difficulty=1,team=2,dirty=true`，无需保存按钮。
  放弃后重新打开 q：`name=q,difficulty=0,team=0,dirty=false`。
- 永久强化：`UPGRADES` 仅 11 项，卡片为 恶魔之心 / 群落火把 / 工匠面包 / 埃癸斯水晶 / 埃癸斯果 /
  奥术水晶 / 银河珍珠 / 黏滑虫饵 / 仙馔密酒 / 撒旦军队 / 超级矿车；没有“· 启用”或“· 解锁”标题。
  开启群落火把后 `unlockedBiomeTorches=true,usingBiomeTorches=true`；开启超级矿车后
  `superCartUnlocked=true,superCartEnabled=true`；关闭对应项会同时关闭两个标志。
- 装备页 `生效装备与社交外观` 主标题保留（20 格）；其 `.sub-section` 直接子项为:
  `subhead(生效装备与社交外观)` → `slots(10格, index 0–9)` → `subhead social-slots-title(社交栏)` →
  `slots(10格, index 10–19)`。预设 1 同样为 `预设 1 · 装备` + 20 格，中间加“社交栏”标题。
  没有把社交槽位拆成第二个顶级 sub-section。
- 截图：`docs/screenshots/editor-overview.png`、`docs/screenshots/equipment-social.png`。

### 3.14 游戏内玩家形象、首次启动引导与主页精简

- 存档行不再渲染任何 SVG 角色；真实游戏内截图来自 Terraria 单人模式“选择玩家”界面的 q 缩略图，
  裁成 `assets/avatar_745e592638173f9293df2bc64b944e56.png`（150×153），通过
  `https://appassets.local/avatar_<外观签名>.png` 加载。签名由发型/发色、皮肤变体、七组颜色、
  20 个防具槽、10 个染料槽、隐藏外观标记和 `hideMisc` 生成 SHA-128 风格 UUID 名。
- 真机读取 q 的 `appearance.signature=745e592638173f9293df2bc64b944e56`，与图片文件名一致；
  `img.complete=true`、`naturalWidth=150`、`img.naturalHeight=153`，渲染尺寸 60×60；
  无匹配签名时显示后备文件图标，不显示错误玩家的形象。
- 首次启动（`onboarded=false`）直接显示“存储权限向导”：4 个 `.onboarding-check` 全部未选时
  “开始”为 disabled；依次勾选 1、2、3 个时仍 disabled，第 4 个勾选后 enabled。
- 点“开始” → `data-onboarding-step=1`，标题“选择存储卷”，内部存储设备
  `/storage/emulated/0` 已选中，有“后退/下一步”；下一步 → 第 2 步，标题“选择读写模式”，
  按 SAF 检测结果显示 4 项，未选择时“下一步”disabled，选择 Shizuku 后 enabled。
- 点完整引导后的“下一步”：`settings.onboarded=true`、`rwMode=shizuku`、`useMode=auto`，
  回到主页并加载 q 的真实游戏截图；强制停止后重新启动不再出现引导页，`onboarded=true` 保留。
- 主页路径行实测只显示 `/sdcard/Android/data/com.and.games505.Terraria`，无绿色状态圆点和
  “· Shizuku”后缀。`docs/screenshots/appearance-clean.png` 与 `vitals-edit.png` 两张未引用截图已删除。
- 设置页点“读写模式”行：不再出现旧 `.choice-modal`，也不直接跳第三页；实际进入
  `data-onboarding-step=0` 的承诺页“存储权限向导”，4 个勾选重置为 0 个，`开始` disabled。
  逐个勾选时前 3 个后仍 disabled，第 4 个后 enabled；点开始→选择存储卷→选择读写模式，
  此页 4 项按顺序检测显示、无预选、Shizuku 可选；选 Shizuku 完成→`rwMode=shizuku`、
  `useMode=auto`，返回设置页。再次进入仍从承诺页且重新要求勾选全部 4 项。
- 向导内“后退”实测逐页返回：读写模式页→存储卷页→承诺页（勾选保留、开始仍可用）；
  不会跳过承诺页。按视频要求没有制作“恭喜/速度百分比”页面。
- 截取游戏角色选择界面后立即关闭游戏；`Players/q.plr` 与 `.bak` 的 SHA-256 均未变化。

### 3.15 SAF 授权模式检测与排序

- 设备：Xiaomi Pad 5 Pro，Android SDK 33；原生 `settings.authModes` 实测
  `{"safDataFolder":false,"safSingleFolder":false,"root":false,"androidSdk":33}`。
- “选择读写模式”页按截图顺序显示 4 项：`saf-data` 存储访问框架（Data 文件夹）→
  `saf-single` 存储访问框架（单个文件夹）→ `shizuku` Shizuku（实验性）→ `root` Root。
  原生以 `Build.VERSION.SDK_INT < Build.VERSION_CODES.R` 判定 SAF 应用目录授权支持；
  Android 11+ 两项 SAF 均为不可用。
- 页面顶部显示黄色提示条“已显示当前设备不支持的授权模式”；两项 SAF 与当前版本的 Root
  均为 disabled 按钮，显示警示三角、红色“不可用”徽标和灰色说明；只有 Shizuku 可选。
  未选择时“下一步”disabled，点选 Shizuku 后 enabled，完成引导后正常回到主页、q 的
  游戏内头像（150×153）加载成功。
- 设置 → 读写模式：重新进入整套向导的承诺页第一步（不是直接跳到模式页）；4 项勾选重置，
  全部重新勾选后才可继续；第三页仍按上述 4 项顺序且仅 Shizuku 可选。完成后
  `rwMode=shizuku`、`useMode=auto` 并回到设置页；无旧 `.choice-modal`，无恭喜页。
- 为了让交接后能看到引导，验证中曾再次清除应用数据并确认停在第一页、Shizuku 仍已授权；
  最终交付前又安装了后续构建并回到编辑器检查新标签与开关。

### 3.16 “药水增益与其他效果”提升为顶级“增益”标签，删除保留说明

- `.tab-btn` 实测 7 个，顺序：概览、背包、装备、外观、存储、增益、更多；新增
  `[data-tab="buffs"]`，在 800px 宽竖屏下 `.tabs` 的 scrollWidth=675、clientWidth=675，
  7 个标签全部可见无横向滚动。
- 点“增益”：`activeTab` 为“增益”，页面只有一张卡片 `.card-title` 为“药水增益与其他效果”，
  eyebrow 为 `POTION BUFFS`，含“添加药水增益”按钮、空状态提示、底部 hint；
  不含旅途能力、存档信息或 `PRESERVATION NOTES`。
- 从该标签点“添加药水增益”仍能打开“编辑药水增益”弹窗（含 `#buff-id` 与关闭按钮）；
  关闭后仍停留在“增益”，`dirty=false`，未写入存档。
- 点“更多”：`.card-title` 只有“旅途能力”和“存档信息”；`PRESERVATION NOTES` / `.note-card` /
  添加增益按钮均不存在，`body.innerText` 也不含 “PRESERVATION NOTES”。
- 截图：`gain-tab-page.png`、`more-tab-after.png`（临时验证截图，不作为 README 配图）。

### 3.17 更多页开关统一

- 问题：浅色主题下 `.toggle span` 仍使用暗色主题的白色半透明轨道，关闭态几乎看不见轨道，
  只剩一个灰点；开启态则显示绿色轨道，看起来不统一。
- 修正：为浅色主题补充 `.toggle span` 的轨道与滑块颜色（关闭态 `rgba(23, 62, 41, 0.17)`、
  开启态 `var(--accent-strong)`、白色滑块与轻微阴影），不改开关尺寸与既有点击逻辑。
- 真机“更多”页实测 6 个布尔开关（时间冻结、上帝模式、冻结降雨、冻结风力、扩大放置范围、
  冻结群落蔓延）均为 `39px × 23px`、`border-radius: 99px`；5 个关闭态轨道
  `rgba(23, 62, 41, 0.17)`，已开启的“扩大放置范围”为 `rgb(17, 118, 81)`，全部轨道可见。
- 截图：`more-toggles-final.png`（临时验证截图）。

### 3.18 删除绿色英文 eyebrow 和图标

- `app.js` 中 7 处 `.eyebrow-sm` 全部移除：背包 `INVENTORY`、装备 `LOADOUTS & EQUIPMENT`、
  存储 `STORAGE`、外观 `APPEARANCE`、增益 `POTION BUFFS`、更多 `JOURNEY POWERS` 与
  `INTEGRITY REPORT`（含各自绿色图标）；保留中文卡片标题和内容。
- 真机逐一核对 7 个标签页：`.page .eyebrow-sm` 数量均为 0，页面文本不含上述英文；
  存储页第一行直接是“四类存储空间”，更多页为“旅途能力 / 存档信息”，增益页为
  “药水增益与其他效果”。截图：`storage-no-eyebrow.png`、`more-no-eyebrow.png`（临时验证）。
- 切换后 `Players/q.plr` SHA-256 仍为 `961ae30b...29222f`（4000 B 原件），`.bak` 仍为
  `cbf2...f3a9e`，`loaded=true`、`dirty=false`。

### 3.19 装备默认预设 1；增益页按 TR Save Editor 重做

- 装备标签：`equipSub` 初始为 `loadout-0`，每次 `set-tab` 进入装备都重置为 `loadout-0`。
  实测子标签只有 3 个 `[预设 1/loadout-0/active]`、`[预设 2/loadout-1]`、`[预设 3/loadout-2]`，
  `.page` 不含“当前装备”；页面标题为“预设 1 · 装备 / 社交栏 / 预设 1 · 染料 / 功能装备 /
  功能染料 / 隐藏外观标记”。q 的 `currentLoadoutIndex=0`，其 `loadouts[0]` 的装备数据为空，
  因此预设 1 显示 20 个空槽位（这是该存档的预设数据）。
- 增益页：实测 44 个 `.buff-slot`，初始均为“无增益 / 0 秒”；工具条有禁用的“全部设为 30 分钟”
  与可用的“全增益列表”。打开“全增益列表”后弹窗标题同名、计数 329 项、`329` 个
  `.buff-pick-item` 与图标；搜索“铁皮” → 1 项；按名称排序首项为“阿比盖尔 #335”；
  图标 `buff_5.png` 等由 `appassets.local` 加载为 32×32（329 个离线图标资源）。
- 选择“铁皮 #5”后进入“编辑药水增益”，`#buff-id=5`、秒数 240、槽位 0；提交后
  `player.buffs[0]={id:5,timeTicks:14400}`、`dirty=true`，增益页首格显示铁皮图标与
  “4 分 0 秒”。点“全部设为 30 分钟”后 `timeTicks=108000`，toast 确认。
- 返回列表并确认放弃后 `loaded=false`、`dirty=false`、回到主页；磁盘 `q.plr` 仍为原始
  4000 字节，SHA-256 `961ae30b...29222f`，`.bak` 仍为 `cbf2...f3a9e`。

### 3.20 七个标签改用提供图标并改名“存储”

- 提供的 7 张小图转换为 PNG 资产：`tab_overview.png`（房子，22×24）、`tab_inventory.png`
  （箱子，32×30）、`tab_equipment.png`（锁子甲，30×20）、`tab_appearance.png`（角色，26×32）、
  `tab_storage.png`（虚空袋，26×34）、`tab_buffs.png`（治疗药水，20×26）、`tab_more.png`
  （信息栏，28×24）；均以 `image-rendering: pixelated` 显示为 20 CSS px。
- 真机标签栏：7 个 `.tab-btn` 的 `img.tab-icon` 全部由 `https://appassets.local/tab_*.png`
  成功加载（naturalWidth 分别 22/32/30/26/26/20/28，complete=true）；顺序为
  概览、背包、装备、外观、存储、增益、更多；导航 `scrollWidth=675`、`clientWidth=675` 无溢出。
- `storage` 标签文本由“储物”改为“存储”；页面标题为“四类存储空间”，全页不再含“储物”。
- 截图：`tabs-custom-icons.png`（临时验证）。

### 3.21 移除玩家形象，改回固定向导占位图；Lucide 图标与去文件夹按钮

- 删除玩家形象相关全部内容：`EditorBridge` 的 `appearanceJson` 字段/生成函数/`appearance` 输出、
  `renderSaveAvatar` 前端渲染、`avatar_745...png` 截图资产、`/avatar_` 资源路由；
  主页条目实测字段只剩 `key,name,valid,world,playerName,difficulty,reason,source`（无 appearance）。
- 主页目标按钮实测只剩 `[刷新存档列表, 设置]`，`.home-titlebar [data-action="choose-folder"]` 为 null；
  玩家名前现为 `guide_avatar`：`guide_placeholder.png`（26×46 原始向导 NPC 像素图，由 App 资源
  路由加载；`complete=true`, `naturalWidth=26`, `naturalHeight=46`），唯一 img 为向导占位图。
- 标签栏改回 SVG 描边 Lucide 图标：`grid=house`、`bag=backpack`、`vest=shield`、`palette`、
  `archive`、`flask=flask-conical`、`more=ellipsis`；`refresh/settings` 也换成 Lucide
  `refresh-cw/settings`。实测 7 个 tab 全部是 `svg` 且无 `img.tab-icon`；概览按钮包含
  house 路径 `M15 21v-8…`；标签顺序不变、仍为“存储”。提供的小图 PNG 资产已删除。
- 最终设备状态：应用停在 q 的概览页（loaded=true, dirty=false）；`q.plr` 仍为原始 4000 字节，
  SHA-256 `961ae30b...29222f`，`.bak` 为 `cbf2...f3a9e`。

### 3.22 全身向导占位图；永久强化改用游戏内物品图标

- 向导占位图修复：把 `.save-row-icon.guide-avatar` 从 48×48 + `overflow:hidden` 改为
  44×56 的 flex 容器；图片改为 `width:auto; height:100%; max-height:100%; object-fit:contain`。
  真机实测容器 `44×56`、图片 `31.65×56`（natural 26×46，完整比例），头、身、腿全部显示，
  不再裁掉下半身；更新 `docs/screenshots/home-light.png`。
- 永久强化 11 项改用游戏内对应物品贴图：恶魔之心 `spr_3335`、火把神的恩宠 `spr_5043`、
  工匠面包 `spr_5326`、活力水晶 `spr_5337`、神盾果 `spr_5338`、奥术水晶 `spr_5339`、
  星系珍珠 `spr_5340`、黏性蠕虫 `spr_5341`、仙馔密酒 `spr_5342`、永恒水晶 `spr_3828`
  （撒旦军队）、矿车升级包 `spr_5289`（超级矿车）。每项 `<img class="upgrade-item-sprite">`
  均 `complete=true`，natural 尺寸 20–36 px，显示框 26×26、`object-fit:contain`；
  11 张全部加载成功、无 SVG 回退；更新 `docs/screenshots/editor-overview.png`。
- 最终设备状态：q 的概览页（loaded=true, dirty=false）；`q.plr` SHA-256
  `961ae30b...29222f`，`.bak` `cbf2...f3a9e`，未写入磁盘。

### 3.23 生命/魔力改用生命水晶与魔力水晶物品图标

- 概览 `.summary-vital.hp` / `.summary-vital.mp`：图标由 `icon('heart')` / `icon('drop')` 改为
  `spriteImg(29, 'vital-item-sprite')` / `spriteImg(109, 'vital-item-sprite')`；实测图片
  `https://appassets.local/spr_29.png`（natural 22×22）、`spr_109.png`（22×24），均
  `complete=true`、显示 17×17，无 svg 回退。
- 点击生命/魔力打开 `.vitals-modal` 后，两块 `.vital-edit-title` 同样为 `spr_29` / `spr_109`，
  natural 22×22 / 22×24，显示 22×22，无 svg；关闭弹窗未改数值，`dirty=false`。
- 更新 `docs/screenshots/editor-overview.png`（概览顶部的生命水晶/魔力水晶）；最终设备停在
  q 的概览页，`q.plr` 仍为原始 4000 字节，SHA-256 `961ae30b...29222f`。

### 3.24 恢复用户提供的七个标签图标并修正显示比例

- 之前误将 7 个标签图标换成 Lucide，现已全部恢复为用户发来的原图（转存为
  `tab_overview.png`、`tab_inventory.png`、`tab_equipment.png`、`tab_appearance.png`、
  `tab_storage.png`、`tab_buffs.png`、`tab_more.png`）；`/tab_` 资源路由已恢复。
- 真机 7 个 `.tab-btn` 均为 `img.tab-icon`、没有 svg，`complete=true`；
  natural 尺寸 22×24 / 32×30 / 30×20 / 26×32 / 26×34 / 20×26 / 28×24。
  显示高度统一 24 px、宽度 auto，实测显示尺寸 22×24 / 25.6×24 / 36×24 / 19.5×24 /
  18.35×24 / 18.46×24 / 28×24，宽高比与 natural 一致（误差 ≤0.001），未拉伸/扭曲。
  导航 `scrollWidth=675`、`clientWidth=675`，7 个标签全部单行可见。
- 更新 `docs/screenshots/editor-overview.png`。主页顶栏的刷新/设置仍为 Lucide 图标；
  生命/魔力、永久强化物品图标不变。最终状态：q 概览页 loaded=true, dirty=false。

### 3.25 精简保存按钮、非增益/主页图标改物品、增益空白位直选 30 分钟

- 保存入口：概览 `.page` 内 `saveBtns=[]`、`.form-actions` 不存在；顶栏按钮仍是
  `[返回存档列表, 另存为, 保存]`（无未保存修改时没有撤销按钮）。物品弹窗 `.modal-foot`
  按钮为 `清空槽位 / 取消 / 确定`，确定按钮没有保存图标；源文件中“保存外观 / 保存 .plr /
  {icon('save')}应用修改”文案已清零；另存文件名弹窗提交也改为“确定”。
- 右上角“保存”按钮的图标改为 `save_floppy.png`（Terraria 移动版 1.3 的软盘保存图标，
  Fandom `File:Floppy.png` 原图 38×28）：natural 38×28、显示 25.78×19、宽高比 1.357
  与 natural 一致、complete=true、按钮内无 svg，文字仍为“保存”；另存为保持文字按钮。
- 外观自动应用：在 `.appearance-form` 将 `#app-hair` 由 98 改为 99 并触发 change 后，
  `player.hairStyle=99`、`dirty=true`、toast“外观已更新”、输入框显示 99，页面无提交按钮；
  点撤销未保存并确认后还原为 98、`dirty=false`。
- 六个页面图标审计（等待懒加载后）：概览 0 svg / 15 图全加载、背包 0 svg / 3 图全加载、
  装备 0 svg / 15 图全加载、外观 0 svg / 2 图全加载、存储 0 svg / 1 图全加载、
  更多 0 svg / 10 图全加载；所有 `page-item-icon`、`badge-item-icon`、`slot-star-icon`、
  `upgrade-item-sprite`、`vital-item-sprite` 均 complete 且有自然宽度。物品栏空槽不再有
  `.slot-plus`/SVG；收藏星标为 `spr_75.gif`（坠落之星）。增益页与主页未改。
- 装备分区图标映射：铁链甲 81、高顶礼帽 239、彩虹染料 1066、阿比盖尔的花 5114、
  鲜艳彩虹染料 2870、蒙眼布 888、FPV飞行眼镜 5452；存储：猪猪存钱罐 87、保险箱 346、
  护卫熔炉 3813、虚空袋 4131；更多旅途能力：附魔日晷 3064、十字章护盾 1613、秒表 3099、
  雨云魔杖 1244、风向标 4075、建筑师发明背包 3061、泰拉刃 757、环境改造枪 779、
  战斗药水 300；校验框钴护盾 156；概览动作强效治疗药水 499 / 金钥匙 327。
- 增益直选：`.buff-toolbar` 只剩 `全增益列表`，无 `[data-action="set-buffs-30min"]`；
  44 个空槽点击后直接出现 `.buff-picker-modal`（标题“全增益列表”、329 项、329 个
  `.buff-pick-item`）；搜索“铁皮”后点选，无需二次确认即 `buff[0]={id:5,timeTicks:108000}`、
  `dirty=true`、弹窗关闭，槽位显示“铁皮 / 30 分 0 秒”，toast“已添加 铁皮 · 剩余 30 分钟”。
  再点该生效槽位打开编辑弹窗，`#buff-id=5`、`#buff-seconds=1800`；撤销后 `buff[0]` 归零、
  dirty=false。原“全部设为 30 分钟”函数/按钮/事件已删除。
- 本机最终状态：q 的概览页（loaded=true, dirty=false）；`q.plr` 仍为 4000 字节、SHA-256
  `961ae30b...29222f`，`.bak` `cbf2...f3a9e`。

### 3.26 小屏手机自适应与分辨率检测（vivo V2509A）

- 新目标设备：vivo V2509A，Android 16 / API 36，物理 1216×2640、560 dpi；
  WebView `innerWidth=347`、`innerHeight=696`、`devicePixelRatio=3.5`，
  `<html data-layout="phone" data-viewport-width="347">`。Shizuku 服务未运行，
  通过 `TerrariaNative.openFile()` 选中 `/sdcard/Download/qtest.png`（q.plr 的测试副本）
  进入编辑器；`player.name=q`、`meta.fileName=qtest.png`、`dirty=false`。
- 改造前：`.tabs clientWidth=320 / scrollWidth=576`，`存储/增益/更多` 三个按钮和它们
  图标在 347px 视口外，只能横向滚动；载入后 `scrollY=171`（沿用向导页滚动位置）。
- 改造后：JS `applyResponsiveLayout()` 在 boot/render/resize/orientationchange 写入
  `data-layout=phone` 与 `data-viewport-width=347`。`.tabs` 折成
  `[[概览,背包,装备,外观],[存储,增益,更多]]` 两行，`clientWidth=scrollWidth=326`，
  标签高 86.7、顶栏高 56，七个图标全部完整可见、无横向溢出。
- 用 `adb shell wm size 1080x2400` 制造第二个分辨率：`innerWidth=308`、
  `data-layout=phone`、`data-viewport-width=308`，仍为 4+3 两行，
  `.tabs clientWidth=scrollWidth=287`，`docW=308`、页面越界元素 0；随后 `wm size reset`
  回到 1216×2640（innerWidth=347）。
- 七页实测（347px）：docW=347、每页越界元素 0。概览 docH=1407；背包 2070（.slots 3 列）；
  装备 2373（3 列）；外观 1435；增益 1641（.buff-slot-grid 2 列，原 1 列）；存储 1823
  （.segmented-many 2×2 网格，列宽 144px）；更多 1722。载入后 `scrollY=0`。
- 其它设备操作：`svc power stayon true` + `settings put global stay_on_while_plugged_in 7`，
  USB powered=true、`mStayOn=true`、`mWakefulness=Awake`。Android 没有可分配的公开
  文件管理器角色（尝试角色分配失败），改用系统“打开方式”选择 MT 管理器并点“总是”：
  `cmd package resolve-activity --brief --user 0 -a VIEW -d file:///sdcard/Download/q.plr
  -t application/octet-stream` 返回 `isDefault=true bin.mt.plus/.OpenFileActivity`；
  实际打开后进入 MT 管理器的 `/sdcard/Download/`。`wm size` 已恢复物理值。
- 最终手机状态：qtest.png 副本的概览页，loaded=true、dirty=false、onboarded=false；
  原 `Players/q.plr` SHA-256 `961ae30b...29222f`、`q.plr.bak` `cbf2...f3a9e` 未改。

### 3.27 新应用图标：用户山景背景 + Terraria 五彩扳手

- 用户提供的 108×108 背景（sha256 `665bb486...a356e90`）复制到
  `branding/ic_launcher_background.png`；按用户后续要求，图标使用 Terraria 游戏内
  “五彩扳手”物品（ID 3625）的 40×40 `spr_3625.png` 原贴图（不用旧版 Fandom 图标）。
- 五彩扳手以 LANCZOS 放大为 68×68（占 108 画布约 63%，居中 x=y=20），并叠加
  σ=2.0、透明度 55%、向下偏移 2px 的深色投影，背景不变形。生成脚本
  `tools/make_launcher_icon.py` 可复现；输出 `docs/screenshots/app-icon.png`
  432×432 预览和 mdpi 48 / hdpi 72 / xhdpi 96 / xxhdpi 144 / xxxhdpi 192。
- 从最终 APK 解出 `res/mipmap-*-v4/ic_launcher.png` 与源图标逐像素比较（RGBA）
  全部一致（diff bbox=None）。之前小屏手机在安装此次图标更新前已从 ADB 断开，
  因此新图标 APK 只在重新连接的平板上 `adb install -r` 成功；手机上的
  `ca19100a…` 响应式版未含此次图标替换，代码/样式与响应式验证不受影响。

### 3.28 0.1：关于页 GitHub 跳转、版本号重置与 README 重构

- `EditorBridge.appVersion`、`build.ps1` 默认值、APK 输出名统一为 **0.1**；versionCode 设为 **3**
  （高于此前内部 1.1.0 的 2，可直接覆盖安装）。`dist/TerrariaEditor-0.1.apk` 重装后在平板
  读取状态得到 `appVersion=0.1`、`loaded=false`、`onboarded=true`。
- 设置 → 关于：删掉“支持格式”行（`document.body.innerText.includes('支持格式')` 为 false）；
  唯一一行是带 GitHub 轮廓标志的 `Terraria Editor` 按钮，标题下只显示“版本 0.1”；
  该行 `data-action=open-github`，`TerrariaNative.openGithub` 存在。点击后实际跳到
  `com.microsoft.emmx/...ChromeTabbedActivity`（系统浏览器），返回后回到本应用。
- `.new` 为 `https://github.com/Awake1mg/Terraria-Editor`（上传目标）。README 重写为
  面向公开用户的项目主页：简介、特色、七页功能表、截图、安装、使用、权限 / 安全、
  兼容性、构建、工程结构、贡献与许可；CHANGELOG 同步收敛为 0.1。
- 最终 0.1 APK：3,305,760 字节，SHA-256
  `083cbc99b343b920764d38ade321f61e25c6107c7717f29b8d867185acbaec2a`（已同步到
  `dist/SHA256SUMS.txt`）。

### 3.29 最终重装

- 最终 APK（版本 0.1：关于页点击 GitHub 标志的 Terraria Editor 跳仓库、仅保留版本说明；含山景+五彩扳手新启动图标、小屏自适应/分辨率检测、精简保存按钮、六个编辑页游戏物品图标、增益空白位直选并默认 30 分钟等）
  重新构建并 `adb install -r --no-incremental` 成功；包大小/哈希见上表。
- 重启后状态：`appVersion=1.1.0`、主题 `system`→light、`useMode=auto`、`rwMode=shizuku`、
  Shizuku 已授权、主页只列 `q.plr`。最后一次验证后应用停在 q 的“更多”页（loaded=true，dirty=false）。
- 测试中发现 `Players/q.plr` 曾被改写为 3824 字节规范输出；已用本地原始备份（4000 字节）恢复，
  重新加载显示 `inputBytes=4000`、`trailingZeroBytes=176`，SHA-256 复核为
  `961ae30b...29222f`；`.bak` 仍为 `cbf2bff98bde687ee0fe1a15f6b4e0d45d83372d4eb0ec4dbf0b48937e4f3a9e`。

## 4. 已知边界

- 当前版本不显示/编辑 `.wld` 世界文件；这符合 1.1.0 的用户要求，世界编辑留待后续版本。
- Android 11+ 的 DocumentsUI 不允许直接把 `Android/data` 选为手动目录，自动读游戏目录需要 Shizuku；
  手动模式用于系统允许的目录副本。
- 6157 张贴图来自 Wiki 而非游戏安装包；13 件无匹配名称的物品显示数字 ID 回退。
- 覆盖保存不会自动创建 `.bak`；界面在操作前给出“无法恢复”的二次确认，请自行备份。
