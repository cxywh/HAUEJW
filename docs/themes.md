# 主题是怎么组织的（加一套新主题要看这个）

`Theme.kt` 里现在是三层，互不牵连：

| 层 | 类型 | 管什么 | 换它要动哪里 |
| --- | --- | --- | --- |
| 配色 | `Palette` | 颜色令牌（`bg`/`card`/`fg`/`accent`/`danger`…） | 只加一条 `Palette` |
| 质感 | `SkinKind` + `Skin` | 描边多粗、阴影多远、角多尖、要不要倒角、要不要纸纹 | 加一个枚举项 + `Ink.kt` 里的画法 |
| 排版 | `TypeScale` | 中文字族、字重、字距、数字用哪套字 | 加一份 `TypeScales.xxx` |

界面代码只认**令牌**，不认主题名：所有颜色走 `C.xxx`，所有形状走 `S.xxx`，所有字号走 `T.title/head/body/note/label/num`。

## 一、加一张新配色（最常见，10 分钟）

比如加一套「森林」皮肤，质感沿用纸墨：

1. `Palettes` 里加一条：

   ```kotlin
   val forest = Palette(
       id = "forest", title = "森林", desc = "深绿纸面、墨线硬边", skin = SkinKind.PAPER,
       bg = Color(0xFFE7EFE3), card = Color(0xFFF3F8EF),
       /* …其余令牌照 ink 的对比关系填，别直接抄渐变… */
   )
   ```

2. 把 id 挂到皮肤的白天/夜晚位上。**一套皮肤现在只有「白天 / 夜晚」两个槽**：

   ```kotlin
   PAPER("纸墨", "MANGA", "米色纸面、墨线描边，像印在纸上", "forest", "ink-night", …)
   ```

3. `Palettes.all` 里加进去。

不用改界面，外观面板会自动多出这张缩略图（缩略图的颜色是从 `Palette` 现取的，不是写死的十六进制）。

跑一遍 `./gradlew testDebugUnitTest`：`ThemeCatalogTest` 会挡掉三种手滑——id 撞车、配色没挂到皮肤上（孤儿配色）、白天/夜晚挂反。

## 二、加一套新皮肤（要做一套新画法时才需要）

以「蓝图」为例（深蓝底 + 白色细描边 + 网格）：

1. `SkinKind` 加枚举项，填名字、文案、`dayId`/`nightId`、几何、排版：

   ```kotlin
   BLUEPRINT("蓝图", "BLUEPRINT", "深蓝图纸、白色细线", "blueprint", "blueprint-night",
       Skins.paper, TypeScales.blueprint),
   ```

2. `Skin` 只管几何，若新皮肤既不是「有框硬边」也不是「方块」，把两个**能力位**按实际填：

   ```kotlin
   data class Skin(
       …
       val framed: Boolean = true,   // 墨线描边 + 直角 + 硬投影
       val blocky: Boolean = false,  // 倒角槽位 + 实色块 + 像素图标
   )
   ```

   界面里几百处 `if (paper)` / `if (pixel)` 问的就是这两位。新皮肤只要能力位填得对，大部分界面**不用改**就会走对分支。

3. 若新皮肤要走自己的画法，在 `Ink/Theme.kt` 的组件里加分支——目前集中的地方：
   - `Ink.kt`：`InkPanel` / `InkButton` / `InkSegmented` / `InkNote` / `InkField` / `SlashHeader` / `pixelBevel`
   - `Panes.kt` 的 `PersonalityCard`：外观面板的缩略图（按 `paper`/`pixel` 画三种示意，新皮肤加一支）
   - `MainActivity.kt`：`pixel` 皮肤会给整棵树套一个 `LocalTextStyle`（Zpix + 关 `includeFontPadding`）
   - `Nav.kt`：`tabIcon` / `tabPixelIcon` / `MeIcon`（material 图标 vs 像素图标）
   - `Board.kt`：课表格子（色块、倒角、字号）——最花的一块

4. 想给某张**主题**单独微调几何/排版（不动整张皮肤），在 `Palettes` 之外加覆盖表即可；`S.skin`/`S.typo` 只读 `C.palette.skin` 这一处，改这里就够。

## 三、能力位速查

`C.palette.paper` / `C.palette.pixel` 不是「是不是纸墨/方块」，是**能力位**：

| 属性 | 含义 | 现在的来源 |
| --- | --- | --- |
| `C.palette.paper` | 有框硬边：墨线描边、直角、硬投影、无渐变 | `SkinKind.geometry.framed` |
| `C.palette.pixel` | 方块：倒角、槽位、实色块、像素字/像素图标 | `SkinKind.geometry.blocky` |
| `S.skin.bevel` | 要不要画倒角 | `Skin.bevel` |
| `S.grain` | 页面要不要铺纸纹点阵 | `Skin.grain` |
| `S.typo` | 这套皮肤用的排版 | `SkinKind.typo` |

所以新皮肤的规则是：**像纸墨就把 `framed` 打开，像方块再把 `blocky` 打开**，不要新增 `isXxx` 布尔。

## 四、还没做、以后要补的

- 一套皮肤只有白天/夜晚两个槽位。要做「同一套皮肤多套配色」得把 `SkinKind.dayId/nightId` 换成 `List<String>`，外观面板加一行色板——`Themes` 已经收口，改起来只动 `Theme.kt` + `ThemePane`。
- 强调色是全局覆盖（`C.setTheme(id, accent)`），不跟着主题分别记住。
- `Board.kt` 里课表格子的几何还有一批 `if (paper)` 写死了间距/圆角，做第四套皮肤时优先把那些挪进 `Skin`。
