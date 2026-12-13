# 创建第一个扩展

打开[食谱](../cookbook/)，选一个接近目标的样例。先只改一个条件或一种颜色，再到[工坊](/playground)检查结果。扫码前核对来源、挂载位置和权限。超过二维码容量时可以导出文件。

也可以在仓库根目录用 Node 创建带类型声明的工程。下面的命令会在新目录 `tide` 中生成主题。

```sh
node plugins/tools/create-bpx.mjs community.studio.tide --slot=theme.skin
node plugins/tools/validate-bpx.mjs tide
```

[选择插槽](./slots) · [使用 AI](../reference/llms) · [投稿和分发](../community/submit)
