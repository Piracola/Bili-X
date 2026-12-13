# 启动图标

桌面负责裁切遮罩。保留透明前景和人物原构图，脸部与播放键放在安全区。不要给弹幕窗补阴影，也不要给头像补圆框。

从仓库根目录运行 [弹幕窗导出](export_play_window.py)、[头像导出](export_frameless_maids.py) 或[主题色板导出](export_theme_icon_palette.py)。位图工具需要 Pillow。重导后用 [deduplicate_launcher_images.py](../../scripts/deduplicate_launcher_images.py) 同步别名，避免破坏现有桌面入口。

标志的字母镂空依赖 evenOdd。修改 [SVG](bilipai-mark.svg) 后用 [sync_bilipai_vector_paths.py](sync_bilipai_vector_paths.py) 同步，从 Android XML 渲染复查，避免只验证源图。
