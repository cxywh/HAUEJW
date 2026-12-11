# 主题结构

`Theme.kt` 三层：

| 层 | 类型 | 管什么 |
| --- | --- | --- |
| 配色 | `Palette` | 颜色令牌 `bg` / `card` / `fg` / `accent` / `danger` … |
| 质感 | `SkinKind` + `Skin` | 描边、阴影、圆角、倒角、纸纹 |
| 排版 | `TypeScale` | 字族、字重、字距、数字字体 |

界面只认令牌：颜色 `C.xxx`，形状 `S.xxx`，字号 `T.title/head/body/note/label/num`。

## 加配色

1. `Palettes` 加一条：

   ```kotlin
   val forest = Palette(
       id = "forest", title = "森林", desc = "深绿纸面、墨线硬边", skin = SkinKind.PAPER,
       bg = Color(0xFFE7EFE3), card = Color(0xFFF3F8EF), /* 其余令牌 */
   )
   ```

2. 挂到皮肤槽位：

   ```kotlin
   PAPER("纸墨", "MANGA", "米色纸面、墨线描边", "forest", "ink-night", …)
   ```

3. `Palettes.all` 加一项。

外观面板自动多一张缩略图（颜色取自 `Palette`）。`./gradlew testDebugUnitTest` 会检查 id 撞车、孤儿配色、昼夜挂反。

## 加皮肤

1. `SkinKind` 加枚举项：

   ```kotlin
   BLUEPRINT("蓝图", "BLUEPRINT", "深蓝图纸、白色细线", "blueprint", "blueprint-night",
       Skins.paper, TypeScales.blueprint),
   ```

2. `Skin` 填能力位：

   ```kotlin
   data class Skin(
       …
       val framed: Boolean = true,   // 墨线描边 + 直角 + 硬投影
       val blocky: Boolean = false,  // 倒角槽位 + 实色块 + 像素图标
   )
   ```

3. 需要专属画法时改这些地方：
   - `Ink.kt`：`InkPanel` / `InkButton` / `InkSegmented` / `InkNote` / `InkField` / `SlashHeader` / `pixelBevel`
   - `Panes.kt` `PersonalityCard`：外观面板缩略图
   - `MainActivity.kt`：`pixel` 皮肤套 `LocalTextStyle`（Zpix + 关 `includeFontPadding`）
   - `Nav.kt`：`tabIcon` / `tabPixelIcon` / `MeIcon`
   - `Board.kt`：课表格子

## 能力位

| 属性 | 含义 | 来源 |
| --- | --- | --- |
| `C.palette.paper` | 有框硬边：墨线、直角、硬投影、无渐变 | `SkinKind.geometry.framed` |
| `C.palette.pixel` | 方块：倒角、槽位、实色块、像素字/图标 | `SkinKind.geometry.blocky` |
| `S.skin.bevel` | 要不要倒角 | `Skin.bevel` |
| `S.grain` | 页面要不要纸纹点阵 | `Skin.grain` |
| `S.typo` | 排版 | `SkinKind.typo` |

## 待办

- 一套皮肤只有白天 / 夜晚两槽；要多配色得把 `SkinKind.dayId/nightId` 换成 `List<String>`
- 强调色是全局覆盖，不按主题分别记
- `Board.kt` 课表格子还有一批写死的间距 / 圆角，做第四套皮肤时挪进 `Skin`
