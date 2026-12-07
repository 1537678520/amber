# 琥珀 Amber

> 把应用封进琥珀里。

一个基于 [Shizuku](https://shizuku.rikka.app/) 的 Android 应用冻结 / 权限审计工具。
不做"一键优化"的玄学，只把"冻结某个应用"这一类事做干净，并且把每次操作都摊开给你看。

- **全功能免费**，无广告、无内购
- **不申请任何系统权限**，所有操作经 Shizuku 以 `shell(2000)` 身份下发
- **不写入 system / vendor**，卸载即完全还原
- **1.2 MB**，Android 8.0+

![概览](docs/poster.png)

## 功能

| | |
|---|---|
| 冻结 / 解冻 | `pm disable-user`，图标变灰、数据保留 |
| 强行停止 | 结束当前全部进程 |
| 禁止后台 | `appops` 切断后台活动与自启动 |
| 批量冻结 | 多选后一次处理，自动跳过系统关键组件 |
| 权限审计 | 列出所有持有危险权限的应用，逐项撤销 |
| AppOps 开关 | 读取剪贴板 / 后台弹出 / 应用列表 / 后台运行 |
| 待机分组 | `active` / `working_set` / `frequent` / `rare` / `restricted` |
| 调校 | 动画缩放、应用内抓取 logcat |
| 命令留痕 | 每次调用的原文、退出码、耗时 |

## 截图

| 概览 | 应用 | 日志 |
|---|---|---|
| ![](docs/poster.png) | ![](docs/banner.png) | ![](docs/square.png) |

> 截图占位，欢迎提交真机截图。

## 技术实现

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
./gradlew assembleOpenRelease
```

产物：`app/build/outputs/apk/open/release/app-open-release.apk`

### 授权功能（可选）

Pro 授权基于 [ThomeAuth](https://www.thomelua.com/)。如果不打算做授权，
跳过这一步即可——`secret.properties` 缺失时授权功能自动关闭，其余功能不受影响。

```bash
cp secret.properties.example secret.properties
# 填入 appId / apiKey / serverX25519 / serverEd25519
```

`secret.properties` 已在 `.gitignore` 中，不会入库。

## 目录

```
app/src/main/java/dev/amber/control/
├── MainActivity.kt        单 Activity + 底部导航
├── MainViewModel.kt       状态、业务编排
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

## 免责声明

本工具通过 Shizuku 执行系统命令，属于对系统的实质改动。
冻结系统应用、清除应用数据等操作有风险，请自行判断后再操作。
因误操作导致的任何问题，作者不承担责任。

## License

[MIT](LICENSE)
