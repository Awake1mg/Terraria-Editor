# 第三方声明

## TEdit / Terraria Map Editor

- 项目：TEdit — Terraria Map Editor
- 来源：<https://github.com/TEdit/Terraria-Map-Editor>
- 许可证：Microsoft Public License (MS-PL)
- 使用的部分：`src/TEdit.Terraria/Data/items.json`、`prefixes.json`、
  `Localization/zh-Hans.json` 中的物品/修饰词 ID、名称、堆叠上限元数据，
  `zh-Hans.json` 中 `buffs` 的增益中文名称/描述，以及公开的玩家文件格式知识。
- 本项目的 `app/assets/catalog.js`、`app/assets/buffs.js` 是上述元数据的衍生作品，
  按 MS-PL 分发；`tools/generate_catalog.py`、`tools/generate_buffs.py` 是生成
  这些显示数据的转换脚本。完整许可证文本见
  [`LICENSES/TEdit-MS-PL.txt`](LICENSES/TEdit-MS-PL.txt)。

TEdit 的版权归 BinaryConstruct 及其贡献者所有。TEdit 与本项目没有隶属或
背书关系；本项目仅复用了其公开的静态游戏数据和格式资料，没有复制 TEdit
的程序代码或美术资源。

## Terraria Wiki 物品贴图

- 来源：Terraria Wiki（中文站 <https://terraria.wiki.gg/zh/>；文件托管在
  `terraria.wiki.gg/images/`）
- 许可证：**Creative Commons Attribution-NonCommercial-ShareAlike 4.0
  International（CC BY-NC-SA 4.0）**，见
  [`LICENSES/Terraria-Wiki-CC-BY-NC-SA-4.0.txt`](LICENSES/Terraria-Wiki-CC-BY-NC-SA-4.0.txt)
  和 <https://creativecommons.org/licenses/by-nc-sa/4.0/>。
- 使用的部分：通过 Wiki API 查询 `File:<英文物品名>.png` 并下载的物品贴图，
  共 6157 个文件（6136 PNG、21 GIF）。这些文件在 APK 中保存为
  `app/assets/spr_<物品 ID>.<扩展名>`，由 `app/assets/sprites.js` 映射到物品
  ID；`tools/wiki_sprite_index.json` 逐条记录物品 ID、Wiki 文件标题、原 URL
  与尺寸，`tools/fetch_wiki_sprites.py` 是可复现的抓取脚本。
- 修饰词分类（通用、近战、远程、召唤、法杖以及饰品词缀的防御、暴击率、
  伤害、移动速度、近战速度、魔力分组）和饰品词缀的公开增益数值参考自
  Terraria Wiki 的 Modifiers 页面（同样的 CC BY-NC-SA 4.0）；只使用事实性
  分类与属性数值，页面文字未直接复制。
- 署名：Terraria Wiki 及相应文件贡献者（见每条索引的 Wiki 文件标题/URL）。
  贴图仅用于在物品栏、装备、储物和编辑弹窗中展示对应物品；没有获得
  Re-Logic 或 Wiki 的额外授权或背书。
- **含这些贴图的 APK、源码包和其他分发物必须遵守 CC BY-NC-SA 4.0 的署名、
  非商业、相同方式共享条款。** 如需商业分发，请从发行物中移除 `spr_*` 文件、
  `sprites.js` 与 `tools/wiki_sprite_index.json`，并改用自己拥有许可的贴图。

## Shizuku API

- 项目：Shizuku-API，<https://github.com/RikkaApps/Shizuku-API>
- 版本：Maven Central `dev.rikka.shizuku:api/provider/shared/aidl:13.1.0`
- 许可证：MIT，见 [`LICENSES/Shizuku-API-MIT.txt`](LICENSES/Shizuku-API-MIT.txt)。
- 使用的部分：`app/libs/shizuku-api-13.1.0.jar`、
  `shizuku-provider-13.1.0.jar`、`shizuku-shared-13.1.0.jar`、
  `shizuku-aidl-13.1.0.jar` 的二进制类以及 `AndroidManifest.xml` 中的
  `ShizukuProvider` 声明。应用使用用户主动授权的 Shizuku 服务运行有限的
  shell 读写操作；Shizuku 管理器应用本身不随本项目分发。

Shizuku-API 的版权归 Rikka 及贡献者所有；本项目与其无隶属或背书关系。

## Terraria

Terraria 是 Re-Logic 的商标和作品。Terraria Editor 是非官方、独立的社区
工具，与 Re-Logic 没有关联，也未获得 Re-Logic 的认可或授权。本项目不包含
游戏程序代码或游戏本体资源；物品贴图与向导占位图来自上面注明的公开托管资源，
增益图标来自 TR Save Editor 的离线资源。

## Lucide 图标

- 项目：Lucide 图标库 <https://lucide.dev>，`lucide-static` v1.95.0，CDN 来源
  <https://cdn.jsdelivr.net/npm/lucide-static@latest/icons/>。
- 许可证：ISC，文本见 [`LICENSES/Lucide-ISC.txt`](LICENSES/Lucide-ISC.txt)。
- 使用部分：等级/标签栏与主页按钮的九个描边图标路径：`house`、`backpack`、`shield`、
  `palette`、`archive`、`flask-conical`、`ellipsis`、`refresh-cw`、`settings`，
  内嵌为 `app/assets/app.js` 中 `ICONS` 的矢量路径。
- Lucide 与本项目无隶属或背书关系。

## 向导占位图与增益图标

- 存档列表名前的占位图是 Terraria 的“向导”（Guide）NPC 像素图，来源为 Terraria Wiki
  Fandom 的 `File:Guide.png`（`https://static.wikia.nocookie.net/terraria_gamepedia/images/7/7f/Guide.png`）。
  它仅作为固定的占位图展示，不再读取或匹配任何玩家外观数据。
- 编辑器右上角“保存”按钮的软盘图标来自 Terraria 移动版 1.3 的游戏内保存图标，来源为
  Terraria Wiki Fandom 的 `File:Floppy.png`
  （`https://terraria.fandom.com/wiki/File:Floppy.png`，原图 38×28）。
- 增益页的 329 个 32×32 增益图标从本机 TR Save Editor APK 的 `assets/buffs/` 离线资源
  对应到 `assets/buff_<ID>.png`，用于显示增益名称与图标。
