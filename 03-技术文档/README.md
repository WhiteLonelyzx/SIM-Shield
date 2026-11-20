# SIM Shield —— TikTok 免拔卡（LSPosed 模块 v1.1）

让 TikTok 读不到「中国 SIM / 中国运营商国家」，从而**插着卡、用手机流量**也能正常刷
（前提：VPN 已开全局 / TUN）。

- 包名：`com.lonix.simshield`
- 体积：12.5 KB
- 依赖：Magisk / KernelSU / APatch + LSPosed（Zygisk 版）
- 原理：只 hook Android 系统 API，不改 TikTok 本体，所以对 TikTok 版本不敏感

---

## 一、安装

1. 装 `simshield.apk`
2. LSPosed 管理器 → 模块 → 启用「SIM 屏蔽」
3. 作用域确认只有 TikTok 三个包（APK 已声明推荐作用域，启用时默认勾好）：
   - `com.zhiliaoapp.musically`（Play 版）
   - `com.ss.android.ugc.trill`（部分地区）
   - `com.zhiliaoapp.musically.go`（Lite）
4. **重启一次手机**（新模块需要重新加载 LSPosed 才有注入）
5. 强制停止 TikTok → 打开

---

## 二、三种模式

配置只有一个文件：`/data/adb/simshield/mode`（不存在 = 默认 kr）

| 内容 | 效果 |
|---|---|
| `kr`（默认） | SIM = 韩国 SK Telecom `45005`，网络国家 `kr`。插卡用流量时前后一致，推荐 |
| `hide` | SIM 状态 = 无卡、运营商国家 = 空。等同物理拔卡 |
| `off` | 完全不 hook（不用卸载就能停用） |
| `kr props` / `hide props` | 在上面基础上额外 hook `android.os.SystemProperties` 的 `gsm.*` 键（默认不开） |

改法：

```bash
su -c 'mkdir -p /data/adb/simshield && echo hide > /data/adb/simshield/mode'
su -c 'echo off > /data/adb/simshield/mode'
su -c 'rm -f /data/adb/simshield/mode'      # 回默认 kr
```

改完强制停止 TikTok 再打开。文件内容只接受上面几个关键字，写脏了会自动按 `kr` 处理。

---

## 三、验证

1. 插卡 + 移动数据 + VPN 全局 → 打开 TikTok，能刷到视频
2. **关注一个人**（教程里最容易坏的一步）
3. 点赞、登录
4. 国内 App 抽查：支付宝、微信、银行、12306、运营商 App
   —— 运营商 App 里看到的 SIM 仍应是国内运营商（说明没误伤）

一键自检（电脑连着手机时）：

```bash
bash 05-测试与验证/verify.sh
```

---

## 四、为什么不会影响国内应用

1. **LSPosed 作用域**：模块只会注入到作用域里勾选的进程
2. **代码内硬白名单**：即使作用域勾错，包名不在 TikTok 三个包内就静默退出
3. **一键停用**：mode 写 `off`

唯一会全局影响的情况：把 **系统框架（android）** 加进作用域 —— 那时所有 App 读到的
SIM 都是韩国卡，运营商/短信/一键登录/银行都可能异常。**不要这么做**，本模块也不需要。

TikTok 里「分享到微信/QQ」不会把 hook 带过去：微信是独立进程，不在作用域内。

---

## 五、排错

| 现象 | 处理 |
|---|---|
| TikTok 还是提示无网络 | ① VPN 是否全局 ② 是否重启过 ③ 切 `hide` 试 |
| 能刷但不能关注 | 切 `hide`（hook 面越小越稳） |
| 打开就闪退 | 切 `off` 排除；仍闪退则是 TikTok 的安全 SDK 在查 Xposed |
| 国内 App 异常 | 检查作用域是否多勾了；正常应只有 TikTok |

---

## 六、构建

需要：JDK 17+（用 21 测的）、Android SDK `build-tools;34.0.0` + `platforms;android-34`。

```powershell
./build2.ps1
# 产物：simshield.apk（用 key.jks 签名，口令 plf110）
```

脚本做的事：javac 编译（src + stubs）→ 打 xposed-stubs.jar 当 classpath → d8 出 classes.dex
→ aapt2 link 出 base.apk → 塞 dex 与 assets/xposed_init → zipalign → apksigner（v3）。

---

## 七、许可与来源

- 思路参考：[NZM7973/TikTokSIMSpoof](https://github.com/NZM7973/TikTokSIMSpoof)（MIT）
  与一篇中文教程（hqyman）总结的检测点；代码独立重写。
- 本模块由 Lonix 编写，随帖发布，可自由查看/修改；二次发布请注明来源。
