# 构建说明

## 依赖

- JDK 17+（实测 JDK 21）
- Android SDK：`build-tools;34.0.0`、`platforms;android-34`
- 签名：`key.jks`（口令 `plf110`，**不在本仓库**，见根目录 `07-签名密钥（不要外发）`）

## 构建

```powershell
./build2.ps1
# 产物：..\simshield.apk
```

脚本内的路径变量：

| 变量 | 默认值 |
|---|---|
| `$SDK` | `%LOCALAPPDATA%\Android\Sdk` |
| `$JDK` | `D:/dsh-toolchains/jdk21/jdk-21.0.12.1+1/bin`（改成你自己的） |
| `$PROJ` | 脚本所在目录 |

## 目录

```
src/com/lonix/simshield/Hook.java   全部逻辑（单文件）
stubs/                              Xposed API 桩，仅编译期使用，不进 dex
assets/xposed_init                 模块入口：com.lonix.simshield.Hook
AndroidManifest.xml                xposedmodule / xposedscope 声明
build2.ps1                         编译 + 打包 + 签名
```

## 改动要点

- 白名单在 `Hook.ALLOW`，加包就改这里（同时改 manifest 的 `xposedscope`）
- 地区值在 `handleLoadPackage` 顶部（`simIso/simOp/simName/simState`）
- 需要更多 hook 点，在 `handleLoadPackage` 里加 `hook(...)` 调用即可，
  每个 hook 都独立 try/catch，缺方法不会崩
