# 按需矢量图标

`:material-icons` 保存项目全部矢量图标定义，手机端、TV 和设计系统共用。图标全部来自
lucide-static（ISC），由 `scripts/gen_lucide_icons.py` 按需生成，不要手工编辑。

```sh
python scripts/gen_lucide_icons.py --lucide <lucide-static 目录或 .tgz> \
    --kotlin material-icons/src/main/kotlin \
    --canonical design-system/src/main/res/drawable \
    --drawables app/src/main/res/drawable
```

脚本扫描各模块源码里实际引用的图标（`Icons.<风格>.<名字>`、`MiuixIcons.<字重>.<名字>`、
显式导入、别名导入、通配符导入），只生成用到的图标；`scripts/lucide_icon_map.csv`
决定每个旧名字映射到哪个 Lucide 图标。产物有三类：

- Kotlin 门面 `com.android.bilix.app.core.ui.icons`（`Icons` / `MiuixIcons` 对象，每个图标一个文件）
- 规范 XML `design-system/src/main/res/drawable/lucide_*.xml`
- 原地覆盖 `app/src/main/res/drawable` 里已映射的图标（文件名不变，保留原有尺寸与 tint）

只生成描边版本：选中态用颜色和指示器表达，不做实心变体。

合并上游改动后，如果带进了 `androidx.compose.material.icons` 或
`top.yukonga.miuix.kmp.icon` 的导入，加 `--migrate-imports` 重新生成并改写导入前缀
（只改代码，不动字符串字面量）。

`lucide.json` 记录来源坐标、许可证与每个产物的 SHA-256。

来源与许可证见仓库根目录 `THIRD_PARTY_NOTICES.md` 和本目录 `LICENSE`。
