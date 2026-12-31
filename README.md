# Leica Gallery Editor Unlock (HyperOS 4.0 / Xposed)

[English](#english) | [中文](#中文)

---

<a id="english"></a>
## English

Lightweight Xposed / LSPosed / Vector module (`io.github.inify.mediaeditorunlock`, `v2.0.0`) that unlocks Leica filters, filter palette V2, cloud filter allowlists, Leica & hidden watermarks, full adjustment controls, and non-CN AI editing features in **Xiaomi Gallery Editor (`com.miui.mediaeditor` `2.11.30.2.2`, from `madrid` OS4.0.100.5.XEOCNXM)** — pure Java with minimal compile-time Xposed stubs, no proprietary Xiaomi binaries or external SDK JARs required.

> For the legacy `2.10.43.3.6-global` version (`com.local.leicaeditor`), check out commit `bb7729b`.
>
> **Disclaimer:** This repository contains only the hook source code and minimal compile-time Xposed stubs. No Xiaomi APKs, DEX, native libraries, watermark assets, or signing keystores are included.

### Tested Environment
- **Device:** Poco F8 Ultra (`myron`, EEA `25102PCBEG`, `SM8850` / Hexagon `V81`)
- **Host ROM:** HyperOS 4.0 (`OS4.0.1.0.XPMEUXM` / Android 17)
- **Target App:** `com.miui.mediaeditor` **`2.11.30.2.2`** (obfuscated class names are version-specific)
- **Framework:** Vector / LSPosed (`xposedminversion=93`, `minSdk=31`, `targetSdk=36`)
- **Scope:** `com.miui.mediaeditor`

### What's Unlocked (`2.11.30.2.2`)

| Category | Features | Hook Targets (`2.11.30.2.2`) |
| :--- | :--- | :--- |
| **Filter palette V2** | `LutPaletteGenerator` / `ColorCardView` (`调色盘`) | `nt.a.d` (appends `Build.DEVICE`) |
| **Classic Leica filters** | 6 classic Leica filters | `nt.b.a()` → `true` |
| **Cloud filter allowlist** | Unlocks device allowlist/blocklist on photo & video cloud filters | `i00.d.<init>`, `kf0.c.<init>` → `["*"]` / `[]` |
| **Leica & hidden watermarks** | Leica watermark group + 11 hidden watermark IDs (`2, 88-92, 104, 111, 9-11`) | `tt.b.b()` → `true`, `am0.{v,w,x,y,z,a0,b0,c0,d0}.g()` → `false` |
| **11 adjustment items** | Keeps AutoEnhance, HSL, ColorSep, Curve, DeNoise, Dispersion, Noise, etc. | `ax.{a2,b2,c2,d2,g2,h2,i2,j2,k2,l2,m2}.test()` → `false` |
| **Non-CN AI gates** | Works in both `PhotoEditor` and `ExternalPhotoEditor` (`:photo_editor`) | `mt.f.a` (`AUTO_ENHANCE`), `mt.b0.a` (`CHANGES_SKY`), `qt.a.d` (`AI_REMOVER`), `mt.i.a` (`certificatesPhoto`), `mt.j.a` (`DEBLUR`) |
| **AI model catalog** | Forces `isSupport = true` for 12 non-CN enums | `io.j.<init>` (`args[5] = true`) |

### Device Verification (`myron` EEA `SM8850`)

| Feature | Status | Notes |
| :--- | :--- | :--- |
| `AI消除` | OK (intermittent first run) | First 1–2 attempts may show an error before succeeding (OpenCL cache init / blocked `mcc-intl.inf.miui.com` / dual `libinpainter.so` mapping if opened after `AI抠图`). |
| `AI超清` | OK | Works normally. |
| `AI去拖影` | OK | Works normally. |
| `AI虚化` | OK | Works normally. |
| `AI换天` | OK | Works normally. |
| `AI抠图` | Partial | Works cleanly on clear foreground subjects (local Qualcomm `image_magic_matting_sd_high/1` MACE v1.1.0 model), though detection can miss/misidentify complex scenes. |
| `AI证件照` / `AI扩图` | Unlocked | Present in AI tab; pending full manual test. |
| `AI构图` | **Excluded** | `ai_composition/13` (`maac_model1.minn`) is precompiled for **`SM8950` / Hexagon `V85` / `QNN v2.47.0`** (`madrid`). `myron` is `SM8850` / `V81` with `libQnnHtp.so` `v2.33.104` (not in `public.libraries.txt`), so it fails at runtime with `libQnnHtp.so not found` / `ret=1`. |

### Explicitly Excluded (CN Region / CN Components / Hardware)
- **CN region (`br0.j.b()`) or CN XiaoAi required:** `mt.a.a` (`AI运镜`), `mt.h0.a` (`AI形象`), `mt.l` (`AI表情`), `mt.b.a` (`AI修图助手`), `mt.c0` (`新春特效`), `qt.a.c` (`LIVE_PHOTO_REMOVE`), `mt.s.a` (`LIVE_PHOTO_ENHANCE`).
- **AI model catalog exclusions:** `VIRTUALIZATION`, `AI_EMOTE_EDGE_CLOUD`, `IMAGE_EDGE_CLOUD_ACTION`, `AI_COMPOSITION`.

> Note: On `2.11.30.2.2`, `经典` and `胶片` watermark tabs appear twice even with no other modules installed — this comes from the stock `madrid` `MiMediaEditor` watermark config.

### Build

Requires JDK 11+ and Android SDK (`build-tools` + `platforms`, defaults to `36.0.0` / `android-36`). No Gradle needed.

```bash
chmod +x build.sh
./build.sh
```

Output: `build/leica-editor-unlock.apk` (signed with `--v4-signing-enabled false` for reliable `f2fs` installs under Vector/LSPosed).

Optional environment variables:
- `ANDROID_HOME` / `ANDROID_SDK_ROOT` — Android SDK path
- `BUILD_TOOLS` — path to specific build-tools dir
- `ANDROID_JAR` — path to specific `android.jar`
- `KEYSTORE`, `KEY_ALIAS`, `KS_PASS`, `KEY_PASS` — custom signing keystore (defaults to auto-generated local `module.keystore`, gitignored)

### Install & Activate

```bash
# Uninstall the legacy 2.10.x module first if present
adb uninstall com.local.leicaeditor

adb install --no-incremental -r build/leica-editor-unlock.apk
```

1. Enable **Leica Gallery Editor Unlock** in LSPosed / Vector.
2. Confirm scope includes **`com.miui.mediaeditor`**.
3. Force-stop Gallery Editor and reopen it:
   ```bash
   adb shell am force-stop com.miui.mediaeditor
   ```
4. Check Xposed logs for `[MediaEditorUnlock]` to confirm hooks loaded cleanly (12 non-CN models, 5 AI gates, 11/11 adj, 9 watermark predicates).

### Project Structure

```text
.
├── AndroidManifest.xml          # Xposed module metadata & scope declaration
├── assets/xposed_init           # Entry class (io.github.inify.mediaeditorunlock.HookEntry)
├── res/values/arrays.xml        # xposed_scope array
├── src/io/github/inify/mediaeditorunlock/
│   └── HookEntry.java           # All hook logic (2.11.30.2.2)
├── stubs/de/robv/android/xposed/ # Minimal compile-time Xposed API stubs
├── build.sh                     # Standalone javac + d8 + aapt2 + apksigner script
├── LICENSE                      # MIT
└── README.md
```

### License
[MIT](LICENSE)

---

<a id="中文"></a>
## 中文

轻量级 Xposed / LSPosed / Vector 模块（`io.github.inify.mediaeditorunlock`，`v2.0.0`），用于解锁**小米相册编辑（`com.miui.mediaeditor` `2.11.30.2.2`，提取自 `madrid` OS4.0.100.5.XEOCNXM）**中的调色盘 V2、徕卡 6 滤镜、云端滤镜白名单、徕卡及 11 款隐藏水印、11 项基础调节与非国行 AI 修图入口。纯 Java + 极简编译期桩文件构建，无需 Gradle 或外置 Xposed SDK。

> 如需适配旧版 `2.10.43.3.6-global`（`com.local.leicaeditor`），请查看历史提交 `bb7729b`。
>
> **声明：** 本仓库仅包含 Hook 源码与最小编译期 Xposed API 桩文件，不含任何小米 APK、DEX、so 库、水印资源或签名密钥。

### 测试环境
- **设备：** Poco F8 Ultra（`myron`，EEA 版 `25102PCBEG`，`SM8850` / Hexagon `V81`）
- **宿主系统：** 澎湃 OS 4.0（`OS4.0.1.0.XPMEUXM` / Android 17）
- **目标应用：** `com.miui.mediaeditor` **`2.11.30.2.2`**（混淆类名绑定版本，升级后需重新适配）
- **框架：** Vector / LSPosed（`xposedminversion=93`，`minSdk=31`，`targetSdk=36`）
- **作用域：** `com.miui.mediaeditor`

### 已解锁功能（`2.11.30.2.2`）

| 分类 | 功能说明 | Hook 目标（`2.11.30.2.2`） |
| :--- | :--- | :--- |
| **调色盘 V2** | `LutPaletteGenerator` / `ColorCardView` 调色盘 | `nt.a.d`（追加 `Build.DEVICE`） |
| **经典徕卡滤镜** | 解锁 6 款经典徕卡滤镜 | `nt.b.a()` → `true` |
| **云端滤镜白名单** | 移除图片与视频云端滤镜的机型白名单/黑名单限制 | `i00.d.<init>`、`kf0.c.<init>` → `["*"]` / `[]` |
| **徕卡与隐藏水印** | 解锁徕卡水印分组 + 11 个隐藏水印 ID（`2, 88-92, 104, 111, 9-11`） | `tt.b.b()` → `true`、`am0.{v,w,x,y,z,a0,b0,c0,d0}.g()` → `false` |
| **11 项调节** | 保留自动调节、HSL、色彩分离、曲线、降噪、色散、颗粒等 | `ax.{a2,b2,c2,d2,g2,h2,i2,j2,k2,l2,m2}.test()` → `false` |
| **非国行 AI 入口** | 同时作用于 `PhotoEditor` 与 `ExternalPhotoEditor`（`:photo_editor`） | `mt.f.a`（`AUTO_ENHANCE`）、`mt.b0.a`（`CHANGES_SKY`）、`qt.a.d`（`AI_REMOVER`）、`mt.i.a`（证件照）、`mt.j.a`（`DEBLUR`） |
| **AI 模型目录** | 为 12 项非国行模型强制 `isSupport = true` | `io.j.<init>`（`args[5] = true`） |

### 真机实测状态（`myron` EEA `SM8850`）

| 功能 | 状态 | 说明 |
| :--- | :--- | :--- |
| `AI消除` | 正常（偶发首开异常） | 前 1–2 次尝试可能异常随后恢复（可能与首次 OpenCL 缓存初始化、`mcc-intl.inf.miui.com` 被拦截或与 `AI抠图` 同进程双版本 `.so` 并存有关）。 |
| `AI超清` | 正常 | 实测可用。 |
| `AI去拖影` | 正常 | 实测可用。 |
| `AI虚化` | 正常 | 实测可用。 |
| `AI换天` | 正常 | 实测可用。 |
| `AI抠图` | 部分场景可用 | 主体清晰的照片可正常抠图（走本地高通旧版 `image_magic_matting_sd_high/1` MACE v1.1.0）；复杂场景可能出现未检测到对象或误检。 |
| `AI证件照` / `AI扩图` | 已解锁 | 已在 AI 修图栏显示，待进一步完整实测。 |
| `AI构图` | **已移除** | `ai_composition/13`（`maac_model1.minn`）为 **`SM8950` / Hexagon `V85` / `QNN v2.47.0`**（`madrid`）预编译模型；`myron` 为 `SM8850` / `V81`（系统 `libQnnHtp.so` 为 `v2.33.104` 且未暴露在 `public.libraries.txt`），运行时报 `libQnnHtp.so not found` / `ret=1`。 |

### 明确排除项（国行地区 / 国行组件 / 硬件限制）
- **依赖国行地区（`br0.j.b()`）或国行小爱：** `mt.a.a`（AI 运镜）、`mt.h0.a`（AI 形象）、`mt.l`（AI 表情）、`mt.b.a`（AI 修图助手）、`mt.c0`（新春特效）、`qt.a.c`（`LIVE_PHOTO_REMOVE`）、`mt.s.a`（`LIVE_PHOTO_ENHANCE`）。
- **AI 模型目录排除：** `VIRTUALIZATION`、`AI_EMOTE_EDGE_CLOUD`、`IMAGE_EDGE_CLOUD_ACTION`、`AI_COMPOSITION`。

> 说明：`2.11.30.2.2` 水印栏出现重复的「经典」「胶片」标签在卸载旧模块后仍存在，属于 `madrid` 版相册编辑本身的水印配置行为。

### 构建方法

需要 JDK 11+ 与 Android SDK（`build-tools` + `platforms`，默认使用 `36.0.0` / `android-36`），无需 Gradle。

```bash
chmod +x build.sh
./build.sh
```

构建产物：`build/leica-editor-unlock.apk`（默认关闭 v4 签名 `--v4-signing-enabled false`，避免 Vector/LSPosed 在 `incremental-fs` 下的启动问题）。

可选环境变量：
- `ANDROID_HOME` / `ANDROID_SDK_ROOT`：Android SDK 路径
- `BUILD_TOOLS`：指定 `build-tools` 目录
- `ANDROID_JAR`：指定 `android.jar` 路径
- `KEYSTORE`、`KEY_ALIAS`、`KS_PASS`、`KEY_PASS`：自定义签名密钥（默认自动生成本地 `module.keystore`，已被 `.gitignore` 忽略）

### 安装与启用

```bash
# 如已安装旧版 2.10.x 模块请先卸载
adb uninstall com.local.leicaeditor

adb install --no-incremental -r build/leica-editor-unlock.apk
```

1. 在 LSPosed / Vector 中启用 **Leica Gallery Editor Unlock**。
2. 确认作用域勾选 **`com.miui.mediaeditor`**。
3. 强行停止相册编辑后重新打开：
   ```bash
   adb shell am force-stop com.miui.mediaeditor
   ```
4. 查看 Xposed 日志中的 `[MediaEditorUnlock]` 标签确认生效（12 个非国行模型、5 个 AI 门控、11/11 调节、9 个水印谓词）。

### 目录结构

```text
.
├── AndroidManifest.xml          # Xposed 模块元信息与作用域声明
├── assets/xposed_init           # 模块入口类（io.github.inify.mediaeditorunlock.HookEntry）
├── res/values/arrays.xml        # xposed_scope 作用域数组
├── src/io/github/inify/mediaeditorunlock/
│   └── HookEntry.java           # Hook 核心逻辑（2.11.30.2.2）
├── stubs/de/robv/android/xposed/ # 最小编译期 Xposed API 桩文件
├── build.sh                     # 独立构建脚本（javac + d8 + aapt2 + apksigner）
├── LICENSE                      # MIT 协议
└── README.md
```

### 许可协议
[MIT](LICENSE)
