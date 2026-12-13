# 投稿和自建订阅源

先在[工坊](/playground)校验，导出可读源码，移除个人凭据。请通过 [Pull Request](https://github.com/Piracola/Bili-X/pulls) 提交扩展，说明用途、访问域名和素材授权。请勿提交绕过付费限制或未经授权分发内容的扩展。

自建源可参考[食谱索引](https://github.com/Piracola/Bili-X/blob/main/plugins/bpx-cookbook/registry.json)。托管可直接下载的文件，为最终文件计算 SHA-256，再更新索引中的版本、下载地址和校验值。先发布文件，最后发布索引，避免客户端读到尚不可用的版本。
