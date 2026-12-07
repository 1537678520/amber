# 琥珀 · 开源仓库速览（README 顶部增强建议）

这份是给 README 做 SEO 优化的补充材料。GitHub 搜索权重在
**描述、话题标签、README 前 200 字**，这三处要精准。

---

## 1. About（仓库描述）

现在是：

> 基于 Shizuku 的 Android 应用冻结 / 权限审计工具

建议改成（加英文关键词，GitHub 搜索主要吃英文）：

```
App freezer & permission auditor for Android via Shizuku — batch freeze, AppOps, standby buckets. No root, no network. | 基于 Shizuku 的应用冻结 / 权限审计工具
```

---

## 2. Topics（话题标签）

已加：`android` `shizuku` `adb` `app-manager` `debloat` `kotlin` `compose` `privacy`

建议再补三个（这些是别人实际会搜的词）：

```
app-freezer
permission-manager
no-root
```

---

## 3. README 第一段

搜索引擎和人都只读开头这几行。现在是：

> 一个基于 Shizuku 的 Android 应用冻结 / 权限审计工具。
> 不做"一键优化"的玄学，只把"冻结某个应用"这一类事做干净……

可以加一句"解决什么问题"，让不懂 Shizuku 的人也留下：

> 手机里那些卸载不掉、又老在后台偷跑的系统应用怎么办？
> 琥珀用 Shizuku 把它们"冻"起来——图标变灰、无法启动、数据一条不少，想用了一条命令解冻。
> 不需要 root，不申请任何系统权限，不联网。

---

## 4. 截图

README 里现在是宣传图占位。真机截图对转化率影响很大——
应用商店和论坛的人都想看"点进去长什么样"。

建议补三张到 `docs/`：

- `screenshot-overview.png` 概览页
- `screenshot-apps.png` 应用列表 + 操作单
- `screenshot-logs.png` 日志页（这张最能体现"命令透明"这个卖点）

手机上截了图，放到 `下载/DSH-Go/Amber/` 告诉我，我帮你压缩、命名、改 README 的引用。

---

## 5. 徽章（可选，但显得专业）

README 顶部可以加：

```markdown
![License](https://img.shields.io/badge/license-MIT-f2a93b)
![Platform](https://img.shields.io/badge/platform-Android%208%2B-f2a93b)
![Size](https://img.shields.io/badge/size-1.2%20MB-f2a93b)
```

颜色用的就是琥珀色 `#F2A93B`，和项目整体一致。

---

## 6. 许可证文件

仓库里已有 `LICENSE`（MIT）。GitHub 会自动识别并在 About 里显示 "MIT license"，
这个标签本身就是一个信任信号——收录站点（IzzyOnDroid、F-Droid）都看这个。

---

## 7. CI（可选）

加一个 `.github/workflows/build.yml` 每次提交自动构建，
README 可以挂 build passing 徽章。这对"这项目还活着"的信号很强。

需要的话我写一个，但注意：**构建需要签名密钥**，
开源仓库里没有，所以 CI 只能构建 unsigned APK 或 debug 包。
