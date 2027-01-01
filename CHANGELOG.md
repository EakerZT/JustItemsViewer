# Changelog

[English README](README.md) | [中文 README](README-zh-CN.md)

## 0.0.10 — 2027-01-01

- Add `HudElement.Fluid` and `IHudBuilder.fluid(...)` / `smallFluid(...)` to render borderless fluid icons in the World Inspection HUD, and apply HUD visibility alpha consistently when rendering fluid fills.
- 为世界信息 HUD 新增 `HudElement.Fluid` 及 `IHudBuilder.fluid(...)` / `smallFluid(...)`，支持无边框流体图标渲染，并统一将 HUD 显隐透明度应用到流体填充绘制。

## 0.0.9 — 2026-12-28

- Fix rectangular ingredient overlay avoidance around top-corner exclusions such as vanilla toasts: keep the grid anchored to its configured horizontal alignment and shift downward instead of pushing the entire panel (along with lookup history and the search bar) sideways; hide the overlay if no aligned space remains.
- 修复矩形布局模式在遇到原版 Toast 等顶角排除区时的避让问题：网格改为始终保持配置的水平贴边对齐并向下让位，不再将整个面板（连带查询历史与搜索框）横向推离边缘；若贴边方向已无可用空间则直接隐藏覆盖层。

## 0.0.8 — 2026-12-27

- Add a built-in World Inspection HUD (`eakerzt.jiv.api.hud`): inspect targeted blocks, fluids, and entities with server-synchronized energy, fluid, and inventory views (NeoForge 26.1 Capabilities), vanilla block/entity providers, survival camouflage protection, top-right harvest tool badges, bottom-edge breaking progress lines, and smooth transition animations.
- 新增内置世界信息 HUD（`eakerzt.jiv.api.hud`）：支持准星查看方块、流体与实体，内置双端同步的通用能量/流体/容器视图（NeoForge 26.1 Capabilities）、原版方块与实体 Provider、生存伪装保护、右上角推荐工具图标与挖掘等级、底部渐入渐出挖掘细线及平滑过渡动画。
- Reuse JIV's Show Recipe / Show Uses keys (`R` / `U`) directly in-world (including direct fluid recipe lookups), add Pin-in-GUI support, target ID/coordinate copying, F3+H developer debug info, built-in themes (`DARK`, `MINIMAL`, `CLASSIC`), customizable anchor/scale/opacity, inventory item mod-name tooltips, and custom harvest tool icon registration via `RegisterJivHudProvidersEvent`.
- 世界内直接复用 JIV 原生查看配方／用途快捷键（默认 `R` / `U`，支持流体直查配方）；支持开界面保留 Pin 面板、复制目标 ID／坐标、跟随 F3+H 的开发者调试信息、三套内置主题（`DARK` / `MINIMAL` / `CLASSIC`）、锚点／缩放／透明度配置、背包物品 Tooltip 模组名显示，以及通过 `RegisterJivHudProvidersEvent` 注册自定义挖掘工具图标（如扳手）。
- Bump JIV network protocol version to `4`.
- JIV 网络协议版本升级至 `4`。

## 0.0.7 — 2026-12-27

- Hover over an item or fluid to see a larger preview. Press `Shift + Z` to toggle it or adjust its size and placement in Item Zoom settings.
- 鼠标悬停在物品或流体上时可查看大图。按 `Shift + Z` 可切换预览，也可以在设置中调整大小和位置。
- JIV now requires NeoForge 26.1.2.130 or later for Minecraft 26.1.2 and ETLib 0.5.5 or later.
- Minecraft 26.1.2 下的最低依赖版本已更新为 NeoForge 26.1.2.130 和 ETLib 0.5.5。

## 0.0.1-alpha-7 — 2026-11-23

Published to Eaker Maven; anonymous downloads and SHA-256/SHA-1 checksums verified.
已发布至 Eaker Maven，并完成匿名下载及 SHA-256／SHA-1 校验。

- Remove maximum-row settings from the ingredient and bookmark sidebars; use the available screen height. Legacy sidebar row limits are ignored.
- 移除物品栏与书签栏的最大行数设置，按可用屏幕高度展示；旧配置中的行数限制不再生效。

- Fix recipe bookmark pagination beside GUI exclusions: use each row’s rendered, unblocked capacity for row breaks and page boundaries, preserving the first available cell on continuation rows. Skip rows with fewer than two usable cells and hide the overlay when none remain. Keep the configured navigation mode and sidebar width unchanged.
- 修复 GUI 避让导致配方收藏逐行偏移：按每页各行实际可用格数计算换行与分页，续行空出第一个可用格；不足两格的行跳过，整页无合格行时隐藏书签栏。保留导航设置与栏宽。

- Add recipe-button direction API (`UP`, `DOWN`, `LEFT`, `RIGHT`), preserving the default upward layout. Left-growing rows retain transfer/bookmark order and right alignment when transfer is hidden. Include left overflow in width calculations.
- 新增配方按钮排列方向 API，默认向上兼容旧布局；向左横排保持“转移、收藏”的顺序，转移隐藏时收藏保持右对齐，并正确计算左侧占用范围。

## 0.0.1-alpha-5 — 2026-10-13

### English

- Add bookmark-group auto-crafting for crafting-grid recipes: configurable `C` key, `Shift + C` for all products and `Shift + Alt + C` for missing products. Reuse inventory, follow dependency order, and confirm each transfer and result on the server.
- Preview each crafting mode with `Shift` / `Shift + Alt`; show ready/not-ready material headings in green/red and a green completion message when all final products already exist.
- Add Shift quantity breakdowns to bookmark item/fluid tooltips, pinned output previews, and replacement panels. Use each item's stack limit and 144 mB for every fluid; leave group-summary quantities as totals.
- Replace persistent shortcut text with a compact `[Alt]` hint and one-shortcut-per-line help using NEI colors. Keep replacement-panel shortcut help below its candidate grid.
- Outline collapsed groups, allow plain left-click to reopen them without changing layout, and fix group-bracket hit detection during smooth scrolling. Alt-clicking a collapsed group's output also reopens the group.
- Update English/Chinese READMEs and local developer Wiki dependency examples to alpha-5. Auto-crafting requires compatible server support.

### 简体中文

- 新增工作台配方的书签组自动合成：合成键默认 `C`，`Shift + C` 全部合成，`Shift + Alt + C` 缺失合成；利用已有库存，按依赖执行，并逐批等待服务端确认填充和产物收取。
- `Shift`／`Shift + Alt` 分别预览两种合成计划；材料标题以绿色／红色显示已备齐／未备齐，最终产物全部存在且无需合成时显示绿色完成提示。
- 书签物品／流体、聚焦产物预览和替换面板支持 Shift 数量拆分说明；物品使用自身堆叠上限，所有流体统一按 144 mB 分组，组线汇总保持总量显示。
- 常驻快捷键说明改为简短 `[Alt]` 提示；展开后每个快捷键单独一行，沿用 NEI 配色，替换面板的快捷键帮助位于候选网格下方。
- 折叠组增加连通线框；左键可展开且保留布局，修复平滑滚动后的分组线点击识别；Alt 点击折叠组产物同样可展开整组。
- 更新中英文 README 与本地开发者 Wiki 的 alpha-5 依赖示例；自动合成需要兼容的服务端支持。

Maven Central: `io.github.eakerzt:jiv-26.1.2-neoforge:0.0.1-alpha-5`.

## 0.0.1-alpha-4 — 2026-10-12

### English

- Add bookmark-group summary tooltips for final outputs, required materials, leftovers, and crafting container returns; hold `Shift` to compare accessible inventory and show intermediate quantities still requiring crafting.
- Include independent item and fluid bookmarks in material planning; display available, missing, leftover, and returned quantities separately, with machine/category badges for intermediate crafts.
- Improve bookmark-group dragging, workspace navigation, recipe-tree layout, and recipe bookmark removal, including removal of individual inputs and persistence of removed slots.
- Fix recipe transfer inventory handling and bookmark page anchoring.
- Update developer Wiki dependency examples and remove alpha-version availability restrictions from API documentation.

### 简体中文

- 新增书签组汇总提示，展示最终产物、材料需求、剩余产物和合成容器返还；按住 `Shift` 对照可用库存，并展示中间材料的待合成数量。
- 独立物品与流体书签参与备料计算；分别展示已有、缺少、剩余与返还数量，并为待合成材料附上机器／分类角标。
- 改进书签组拖拽、书签空间导航、制作树布局与配方取消收藏，支持移除单个原料并保存移除状态。
- 修复配方填充的库存处理和书签分页锚点。
- 更新开发者 Wiki 依赖示例，移除 API 文档中的 alpha 版本适用限制。

Published to Maven Central: `io.github.eakerzt:jiv-26.1.2-neoforge:0.0.1-alpha-4`.
已发布到 Maven Central：`io.github.eakerzt:jiv-26.1.2-neoforge:0.0.1-alpha-4`。

## 0.0.1-alpha-3 — 2026-10-08

### English

- Add GTNH NEI-inspired bookmark workspaces, subgroups, item/recipe layouts, recipe-chain calculations, and a crafting tree.
- Separate item bookmarks (`A`), single-output recipe bookmarks (`Ctrl + A`), and all-output recipe bookmarks (`Ctrl + Shift + A`); repeat the same shortcut to remove its record.
- Merge equal inputs within a recipe. Persist selected outputs, substitute ingredients, amounts, input order, grouping, and collapsed state; retain old and unresolved bookmark records.
- Add live drag placeholders: reorder whole recipes, inputs within their recipe, independent items, and entire subgroups with `Ctrl + Left-drag`. Support placement after the final subgroup.
- Add recipe hover backgrounds, candidate tooltips with current-selection highlighting, reusable-input markers, and crafting-medium/category badges in the crafting tree.
- Use `Ctrl + Wheel` over substitute inputs to choose candidates and over outputs to adjust recipe batches. Remove group-wide quantity adjustment from subgroup brackets and the title counter.
- Open the crafting tree from a subgroup bracket or the title counter with the configured Show Recipes key (default `R`). Remove the old `T` shortcut and ordinary title-click mode switching.
- Add `Ctrl + C` ingredient-name copying, bookmark container-material retrieval, inventory snapshots, tree zoom/pan/collapse, and material statistics.
- Enable bookmarks and history by default, place history on the right, move visibility options into settings, and remove bottom visibility/page controls. Standardize navigation button sizes.
- Fix output usage lookup, empty-slot page-anchor crashes, drag target indices, and input sorting that shifted unrelated recipes or lost its preview on release.
- Extend recipe-screen integration and slot metadata APIs. See the developer Wiki for category side panels and non-consumed/chance markers.
- Provide English and Simplified Chinese READMEs; preserve GTNH NEI texture attribution and license notices.

### 简体中文

- 新增参考 GTNH NEI 的独立书签组、子分组、物品／配方布局、配方链计算和制作树。
- 区分物品收藏（`A`）、单产物配方收藏（`Ctrl + A`）与全产物配方收藏（`Ctrl + Shift + A`）；重复同一快捷键取消对应记录。
- 合并同一配方内的相同原料，保存产物范围、替代材料、数量、原料顺序、分组及折叠状态；保留旧记录和无法解析的条目。
- `Ctrl + 左键拖拽` 实时显示占位预览，可排序整条配方、本配方内原料、独立物品和整个子分组，支持放到最后子分组之后。
- 新增配方悬停背景、候选材料提示与当前选项高亮、不消耗原料标记，以及制作树的合成媒介／分类角标。
- 可替换原料上 `Ctrl + 滚轮` 选择候选，产物上调整配方批次；移除分组线和标题数字上的整组滚轮调量。
- 分组线及标题数字区域使用查看合成方式快捷键（默认 `R`）打开制作树，移除原 `T` 入口及普通标题点击切换模式。
- 新增 `Ctrl + C` 复制材料名称、从容器取料、背包快照、制作树缩放／平移／折叠和材料统计。
- 书签与历史默认开启，历史默认位于右侧；显示选项移入设置，移除底部显示和分页控件，统一导航按钮尺寸。
- 修复产物用途查询、空槽位分页锚点崩溃、拖拽目标索引，以及原料排序带动其他配方或松手丢失预览的问题。
- 扩展配方界面集成及槽位元数据 API；分类侧面板和不消耗／概率标记详见开发者 Wiki。
- 提供默认英文及简体中文 README，保留 GTNH NEI 贴图署名和许可证说明。

Published to Maven Central: `io.github.eakerzt:jiv-26.1.2-neoforge:0.0.1-alpha-3`.
已发布到 Maven Central：`io.github.eakerzt:jiv-26.1.2-neoforge:0.0.1-alpha-3`。
