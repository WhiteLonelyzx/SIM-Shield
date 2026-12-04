## 下载

两个下载源，任选其一：

- **GitHub**：https://github.com/WhiteLonelyzx/SIM-Shield/releases
- **备用（自建）**：https://lonixbox.xyz/mods/root/sim-shield/

> 两处内容一致；GitHub 打不开时走备用。

# SIM Shield —— TikTok 免拔卡（LSPosed 模块）

让 TikTok 读不到「中国 SIM / 中国运营商国家」，插着卡、用手机流量也能正常刷。
不改 TikTok 本体，只 hook Android 系统 API。

- 包名：`com.lonix.simshield`　版本：v1.1　体积：12.5 KB
- 依赖：Magisk / KernelSU / APatch + LSPosed（Zygisk）
- 模式：`kr`（默认，伪装韩国 SK Telecom）/ `hide`（等同拔卡）/ `off`（停用）

## 安装

1. 装 [simshield.apk](https://git.lonixbox.xyz/lonix/SIM-Shield/raw/branch/main/01-必装文件（装这个）/simshield.apk)
2. LSPosed 启用 → 作用域只有 TikTok（已声明推荐作用域，默认勾好）
3. 重启手机 → 打开 TikTok

## 文档

| 文件 | 内容 |
|---|---|
| [00-先看这里（发布说明）.txt](00-先看这里（发布说明）.txt) | 发布包结构、版本要点、回滚 |
| [03-技术文档/README.md](03-技术文档/README.md) | 完整使用说明（安装/模式/验证/排错/构建） |
| [03-技术文档/原理与Hook点.md](03-技术文档/原理与Hook点.md) | 检测点、hook 清单、与上游模块对比 |
| [03-技术文档/上机前风险评估.md](03-技术文档/上机前风险评估.md) | 风险清单（ToS/封号/兼容性） |

## 源码

`04-源码/`（单文件 Hook.java + Xposed 桩 + 构建脚本）。签名密钥不入库。

## 为什么不会误伤国内 App

1. LSPosed 作用域
2. 代码内硬白名单（只认 3 个 TikTok 包，勾错也不生效）
3. `mode=off` 一键停用

**不要**把「系统框架」加进作用域。

## 许可

思路参考 NZM7973/TikTokSIMSpoof（MIT）与一篇中文教程；代码独立重写。
本模块由 Lonix 编写，可自由查看/修改，二次发布请注明来源。
