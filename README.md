# 琥珀 Amber

**App freezer & permission auditor for Android via Shizuku. No root, no network, 1.2 MB.**
**基于 Shizuku 的 Android 应用冻结 / 权限审计工具。不 root、不联网。中英双语。**

> 手机里那些卸不掉、又老在后台偷跑的应用怎么办？
> 琥珀用 Shizuku 把它们「冻」起来——图标变灰、无法启动、数据一条不少，想用了一条命令解冻。

[![License](https://img.shields.io/badge/license-MIT-f2a93b?style=flat-square)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-f2a93b?style=flat-square)](https://developer.android.com)
[![Size](https://img.shields.io/badge/size-1.2%20MB-f2a93b?style=flat-square)](https://github.com/1537678520/amber/releases)
[![Shizuku](https://img.shields.io/badge/requires-Shizuku-f2a93b?style=flat-square)](https://shizuku.rikka.app/)

![Amber](docs/poster.png)

---

## English

**Amber** is a small utility that freezes Android apps through Shizuku. Frozen apps keep all
their data but cannot launch, cannot run in the background and stop sending notifications.
One command brings them back.

Free and open source, no ads, no in-app purchases. It requests no dangerous permissions —
every write goes through a shell process borrowed from Shizuku. Nothing is written to
`system` or `vendor`, so uninstalling restores everything.

### Features

| | |
|---|---|
| Freeze / unfreeze | `pm disable-user`, icon greys out, data kept |
| Batch freeze | Select many apps at once; critical components are skipped automatically |
| Permission audit | List every app holding dangerous permissions, revoke one by one |
| AppOps toggles | Clipboard, background pop-ups, package visibility, background execution |
| Standby buckets | `active` / `working_set` / `frequent` / `rare` / `restricted` |
| Tweaks | Animation scale 0.5x–1.5x, in-app logcat capture |
| Command log | Every command with its exit code and elapsed time, failures included |

### Requirements

Android 8.0+ and [Shizuku](https://shizuku.rikka.app/) with its service started
(once per boot, via ADB or root). The app has a download link built in.

### Install

Download from [Releases](https://github.com/1537678520/amber/releases/latest).

---

## 中文

琥珀是一个基于 [Shizuku](https://shizuku.rikka.app/) 的应用冻结工具。
被冻结的应用数据一条不少，但无法启动、不会后台运行、不再推送，需要时一条命令解冻。

完全开源免费，无广告无内购。不申请任何危险权限——所有写操作都通过 Shizuku
借来的 shell 进程下发，不写入 `system` / `vendor`，卸载即完全还原。

### 功能

| | |
|---|---|
| 冻结 / 解冻 | `pm disable-user`，图标变灰、数据保留 |
| 批量冻结 | 多选后一次处理，系统关键组件自动跳过 |
| 权限审计 | 列出所有持有危险权限的应用，逐项撤销 |
| AppOps 开关 | 读取剪贴板 / 后台弹出 / 应用列表 / 后台运行 |
| 运行状态 | 前台 / 后台应用列表，支持分屏与双开 |
| 暂停 / 延时 | `pm suspend`，可设定时间后自动执行 |
| 标签分组 | 自定义标签，按组筛选 |
| 待机分组 | `active` / `working_set` / `frequent` / `rare` / `restricted` |
| 调校 | 动画缩放 0.5x~1.5x，应用内抓取 logcat |
| 命令留痕 | 每次调用的原文、退出码、耗时，失败也照记 |

### 使用前提

Android 8.0+，以及已经启动服务的 [Shizuku](https://shizuku.rikka.app/)。
应用内有下载链接。

### 安装

从 [Releases](https://github.com/1537678520/amber/releases/latest) 下载。

---

## Screenshots

| Overview | Apps | Command log |
|---|---|---|
| _待补_ | _待补_ | _待补_ |

> 真机截图待补充。熟悉这个项目的朋友欢迎提交 PR。

---

## 技术实现 / How it works

### 命令通道

所有写操作都通过 Shizuku 拿到一个 shell 进程执行，应用自身不声明任何危险权限：

```kotlin
val p = Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null)
```

注意 Shizuku 13.x 把 `newProcess` 收成了 private，本项目用反射调用；同时
`ShizukuRemoteProcess` 没有实现带超时的 `waitFor(long, TimeUnit)`，
调用它会抛 `process hasn't exited`，所以这里用的是它自己的 `waitForTimeout()`。

### 命令字符串不在安装包里

高危命令（`pm disable-user` 之类）在源码里不是字面量，而是由 `native/vmgen.py`
拆成 2~4 字节的碎片、逐片异或加密，编成一段字节码：

```
字节码格式
0x01..0x7F   取第 (op-1) 个加密碎片 → 解密后追加
0x81..0x8F   追加第 (op & 0x0F) 个运行时参数
0x00         结束
```

运行时由 `libambercore.so` 里的微型 VM 拼装。效果是：

```bash
$ strings libambercore.so | grep -iE "disable|revoke|kill-all"
(无输出)
$ strings classes.dex | grep -c "disable-user"
0
```

`vmgen.py` 每次运行都会生成新的随机密钥，`amber_prog.h` 是生成产物。

### 完整性自检

签名证书的 SHA-256 烧在原生库的只读段里，比对逻辑也在 native：

```c
static const unsigned char EXPECT_SIG[32] = { 0xbb, 0x8e, ... };
```

- 启动时校验一次，失败则停用特权功能
- 运行中**每 7 次命令抽检一次**，失败静默降级（返回非 0、无输出），不给明确的定位点
- 校验点不在启动入口，而在命令通道里

### 混淆

R8 full mode + 自定义混淆字典（`app/obfuscation-dict.txt`）+ `-repackageclasses`。
`MainViewModel` 编译后是 `o.o90`。

### 国际化

界面文案走 `i18n/L.kt` 的 `L(zh, en)`，跟随系统语言。
没用 `values-en/` 资源体系——界面里有大量运行时拼接的文案（`"已冻结 $label"`），
资源文件处理不了这种组合。

---

## 构建

### 环境

```
JDK 17 · Gradle 8.13 · AGP 8.13.2 · Kotlin 2.0.21 · compileSdk 36 · minSdk 26
```

### 1. 签名

```bash
keytool -genkeypair -v -keystore keystore/amber.jks -alias amber \
  -keyalg RSA -keysize 2048 -validity 10000
```

复制 `keystore.properties.example` 为 `keystore.properties` 并填写。

### 2. 刷新原生库里的签名指纹

否则自编译的包会被判定为"被篡改"：

```bash
keytool -exportcert -alias amber -keystore keystore/amber.jks -storepass <密码> -file cert.der
sha256sum cert.der
python3 native/setsig.py <64位hex>
```

### 3. 编译原生库

需要 clang 与 Android sysroot：

```bash
cd native && ./build.sh
```

### 4. 编译 APK

```bash
./gradlew assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`

### 授权功能（可选）

仓库构建时不启用授权校验（`LICENSE_ENABLED = false`），全部功能直接可用。

如需接入 [ThomeAuth](https://www.thomelua.com/) 卡密体系：

```bash
cp secret.properties.example secret.properties
# 填入 appId / apiKey / serverX25519 / serverEd25519
```

`secret.properties` 已在 `.gitignore` 中，不会入库。

---

## 目录

```
app/src/main/java/dev/amber/control/
├── MainActivity.kt        单 Activity + 底部导航
├── MainViewModel.kt       状态、业务编排
├── i18n/
│   └── I18n.kt            中英双语取词
├── core/
│   ├── Shell.kt           Shizuku 执行器（反射 newProcess + 超时回收 + 抽检）
│   ├── Ops.kt             参数白名单校验 + 命令下发
│   ├── Guard.kt           原生桥接
│   ├── AppRepo.kt         应用列表 / 危险权限 / 签名
│   ├── ThomeCrypto.kt     X25519 / HKDF / ChaCha20-Poly1305 / Ed25519
│   ├── ThomeClient.kt     授权协议客户端
│   └── OpLog.kt           命令流水
├── ui/                    主题、组件、各页面
└── native/
    ├── ambercore.c        微型 VM + SHA-256 + 签名校验
    ├── vmgen.py           字节码生成器
    └── setsig.py          刷新签名指纹
```

## 已知限制

- 部分系统应用的权限由系统固定，撤销会返回非 0，日志里可见
- 冻结系统组件可能影响依赖它的功能，建议只冻结用户应用
- Shizuku 服务被杀掉后需要重新启动
- 桌面、系统 UI、设置、电话、权限控制器这几类硬拦截，不允许冻结

## 免责声明 / Disclaimer

本工具通过 Shizuku 执行系统命令，属于对系统的实质改动。
冻结系统应用、清除应用数据等操作有风险，请自行判断后再操作。
因误操作导致的任何问题，作者不承担责任。

This tool executes system commands through Shizuku. Freezing system apps or clearing
app data carries risk. Use at your own judgement; the author takes no responsibility
for any damage caused by misuse.

## License

[MIT](LICENSE)
