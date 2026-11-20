# 原理与 Hook 点

## 一、TikTok 凭什么判断「你在国内」

TikTok 国际版启动时读 SIM 与网络的国家/运营商，判断是否在支持地区。用到的接口几乎都在
`android.telephony` 包里：

| 接口 | 返回什么 | 中国卡/中国网络下 |
|---|---|---|
| `TelephonyManager.getSimOperator()` | MCC+MNC | `46000` 一类 |
| `getSimOperatorName()` | 运营商名 | 中国移动 等 |
| `getSimCountryIso()` | SIM 国家 | `cn` |
| `getSimState()` | 卡状态 | `READY` |
| `getNetworkOperator()` | 当前网络 MCC+MNC | `46000` |
| `getNetworkCountryIso()` | 网络国家 | `cn` |
| `hasIccCard()` | 是否插卡 | `true` |
| `SubscriptionManager.getActiveSubscriptionInfoList()` | 订阅列表 | 有 1~2 条 |

只要其中任一条露出「cn / 460」，TikTok 就可能报「无网络连接」或限制功能。

## 二、本模块怎么做

不改 TikTok 一行代码，只在**目标进程内**把这些方法的返回值换掉。设成「韩国」时：

```
getSimOperator()      -> "45005"        # MCC 450 = 韩国, MNC 05 = SK Telecom
getSimOperatorName()  -> "SK Telecom"
getSimCountryIso()    -> "kr"
getSimState()         -> 5 (READY)
getNetworkOperator()  -> "45005"
getNetworkCountryIso()-> "kr"
hasIccCard()          -> true
SubscriptionManager   -> 空列表（与上游模块一致）
```

设成 `hide` 时全部反过来：返回空串 / `SIM_STATE_ABSENT` / `false`，等同拔卡。

## 三、完整 hook 清单

**TelephonyManager**（每个方法都尝试无参 + `int` 参数两个重载，缺的静默跳过）：

`getSimState`、`getSimOperator`、`getSimOperatorName`、`getSimCountryIso`、
`getNetworkCountryIso`、`getNetworkOperator`、`getNetworkOperatorName`、
`hasIccCard`、`getSimSerialNumber`、`getSubscriberId`、`getLine1Number`、`isNetworkRoaming`

**SubscriptionManager**：`getActiveSubscriptionInfoList`、`getActiveSubscriptionInfoCount`、
`getActiveSubscriptionInfo`、`getActiveSubscriptionInfoForSimSlotIndex`

**可选（默认关，mode 里加 `props` 才开）**：`android.os.SystemProperties.get()`
的 `gsm.sim.operator.*` / `gsm.operator.*` / `gsm.sim.state` 键。

## 四、为什么默认不开 SystemProperties

系统属性是框架层公共数据，改它等于在目标进程里"改了整台手机的认知"，比只改 API 返回值风险大：

- 上游开源模块（NZM7973/TikTokSIMSpoof）与那篇中文教程都**没有**动系统属性；
- 中文教程作者明确提到：用了别人的模块之后**「无法关注」** —— 说明 hook 面越大越容易破坏功能。

所以本模块把它做成可选，默认只动 API 返回值。

## 五、与上游模块的差异

| | TikTokSIMSpoof（上游） | 本模块 |
|---|---|---|
| 模式 | 隐藏 / 多地区预设（US/JP/KR/TW/HK/SG），界面点选 | kr / hide / off，靠文件 |
| hook 面 | TelephonyManager 8 个 + SubscriptionManager | 12 + 6（含更全的重载） |
| 防误伤 | 无（全靠作用域） | 代码内硬白名单 + 声明推荐作用域 |
| 停用 | 管理器里停用 | 额外支持 mode=off |
| 界面 | 有 | 无（12.5 KB） |

两者可以互为备份：本模块出问题时，装上游那个再试。

## 六、验证思路

hook 生效的直接证据是 LSPosed 日志里出现 `[SIMShield] loaded in <包名> mode=<模式>`；
间接证据是 TikTok 能在插卡 + 流量下正常刷、能关注。见 `05-测试与验证/verify.sh`。
