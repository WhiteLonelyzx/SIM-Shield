# 更新日志

## v1.1 — 2026-11-20

**主题：不再可能误伤国内 App，并支持一键停用**

- 新增 **代码内硬白名单**：只认 `com.zhiliaoapp.musically` / `com.ss.android.ugc.trill` /
  `com.zhiliaoapp.musically.go`。即使 LSPosed 作用域勾错，也不会 hook 其它进程
- 新增 manifest `xposedscope` 声明：LSPosed 启用模块时默认只勾这三个包
- 新增 `off` 模式：`/data/adb/simshield/mode` 写 `off` 立即停用，不必卸载/重启
- `mode` 文件内容白名单校验，写脏自动回落 `kr`
- 真机验证：一加 Ace 5 竞速版 PLF110 / Android 17 / KernelSU / LSPosed 2.2.1

## v1.0 — 2026-11-20

首个版本。

- `TelephonyManager` 12 个方法（含 `int` 重载）：`getSimState` `getSimOperator`
  `getSimOperatorName` `getSimCountryIso` `getNetworkCountryIso` `getNetworkOperator`
  `getNetworkOperatorName` `hasIccCard` `getSimSerialNumber` `getSubscriberId`
  `getLine1Number` `isNetworkRoaming`
- `SubscriptionManager` 4 个方法（订阅列表/计数）
- 两种模式：`kr`（默认，伪装韩国 SK Telecom 45005）、`hide`（等同拔卡）
- 可选 `props`：额外 hook `android.os.SystemProperties` 的 `gsm.*` 键（默认关闭）
