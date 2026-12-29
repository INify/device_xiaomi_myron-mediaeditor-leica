# Leica Gallery Editor Unlock (HyperOS 4.0 / Xposed)

[English](#english) | [中文](#中文)

---

<a id="english"></a>
## English

Lightweight Xposed / LSPosed / Vector module (`com.local.leicaeditor`) that unlocks Leica filters, filter palette, cloud filter allowlists, watermarks/frames, and full adjustment controls in **Xiaomi Gallery Editor (`com.miui.mediaeditor` `2.10.43.3.6-global`)** — no proprietary Xiaomi binaries or external Xposed SDK JARs required.

> **Disclaimer:** This repository contains only the hook source code and minimal compile-time Xposed stubs. No Xiaomi APKs, assets, or signing keystores are included.

### Tested Environment
- **Device:** Poco F8 Ultra (`myron`, EEA `25102PCBEG`)
- **Host ROM:** HyperOS 4.0 (`OS4.0.1.0.XPMEUXM` / Android 17)
- **Target App:** `com.miui.mediaeditor` **`2.10.43.3.6-global`** (obfuscated class names are version-specific)
- **Framework:** Vector / LSPosed (`xposedminversion=93`, `minSdk=31`, `targetSdk=36`)
- **Scope:** `com.miui.mediaeditor` (and `com.miui.gallery` for capability cache sync)

### What's Unlocked

| Category | Features | Hook Targets (`2.10.43.3.6-global`) |
| :--- | :--- | :--- |
| **Classic Leica filters** | 6 classic Leica filters in both photo & video editors | `bm.a.c()` → `true` |
| **Filter palette** | Filter V2 / `ColorCardView` palette (`调色盘`) | `tm.p.b(ex.a.d)` → `true` |
| **Cloud filter allowlist** | Unlocks device allowlist/blocklist on photo & video cloud filters | `w30.d.<init>`, `ri0.d.<init>` → `["*"]` / `[]` |
| **Watermarks & frames** | Bypasses watermark category/device/region/time filter & Leica-photo EXIF checks | `ta0.x0.a`, `ta0.e1.a`, `kx.a.a` |
| **11 adjustment items** | Keeps HSL, ColorSep, Curve, DeNoise, Dispersion, Noise, AutoAdjust, etc. | `q00.{w1,y1,z1,a2,b2,c2,q1,r1,s1,t1,x1}.test()` → `false` |
| **Local AI gates** | `AUTO_ENHANCE`, AI menu path, ID photo gate, and 10 catalog flags (`es.j.<init>`) | `dx.f.a`, `dx.g.c`, `dx.j.a`, `es.j.<init>` |

### Removed / Untouched
- **Removed cloud-only AI hooks** (broken on EEA Global ROM where `j1.a() == false`): `dx.a.a` (AI camera movement / image-to-video), `dx.h0.a` (`VIRTUALIZATION` / AI portrait), `dx.k.a` (`DEBLUR`).
- **Native `AI 超清` (`dx.o.b`):** Untouched (cloud queue/rate-limit behavior is server-side).
- **Leica Moment (`徕卡一瞬`):** Hook stubs (`dx.s.a`, `hookLegendary`, `hookGalleryProvider`, `hookGalleryCapabilityCache`) are still present in [`LeicaEditorHook.java`](src/com/local/leicaeditor/LeicaEditorHook.java) untouched, though the entry does not surface on non-Ultra / EEA Global `myron`.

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
- `KEYSTORE`, `KEY_ALIAS`, `KS_PASS`, `KEY_PASS` — custom signing keystore (defaults to auto-generated local `module.keystore`, which is gitignored)

### Install & Activate

```bash
adb install --no-incremental -r build/leica-editor-unlock.apk
```

1. Enable **Leica Gallery Editor Unlock** in LSPosed / Vector.
2. Confirm scope includes **`com.miui.mediaeditor`** and **`com.miui.gallery`**.
3. Force-stop both apps and reopen Gallery Editor:
   ```bash
   adb shell am force-stop com.miui.mediaeditor
   adb shell am force-stop com.miui.gallery
   ```
4. Check Xposed logs for `[LeicaEditor]` to confirm hooks loaded cleanly.

### Project Structure

```text
.
├── AndroidManifest.xml          # Xposed module metadata & scope declaration
├── assets/xposed_init           # Entry class (com.local.leicaeditor.LeicaEditorHook)
├── res/values/arrays.xml        # xposed_scope array
├── src/com/local/leicaeditor/
│   └── LeicaEditorHook.java     # All hook logic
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

轻量级 Xposed / LSPosed / Vector 模块（`com.local.leicaeditor`），用于解锁**小米相册编辑（`com.miui.mediaeditor` `2.10.43.3.6-global`）**中的徕卡经典滤镜、调色盘、云端滤镜白名单、水印/画框与 11 项基础调节。纯 Java + 极简编译期桩文件构建，无需 Gradle 或外置 Xposed SDK。

> **声明：** 本仓库仅包含 Hook 源码与最小编译期 Xposed API 桩文件，不含任何小米 APK、资源文件或签名密钥。

### 测试环境
- **设备：** Poco F8 Ultra（`myron`，EEA 版 `25102PCBEG`）
- **宿主系统：** 澎湃 OS 4.0（`OS4.0.1.0.XPMEUXM` / Android 17）
- **目标应用：** `com.miui.mediaeditor` **`2.10.43.3.6-global`**（混淆类名绑定版本，升级后可能失效）
- **框架：** Vector / LSPosed（`xposedminversion=93`，`minSdk=31`，`targetSdk=36`）
- **作用域：** `com.miui.mediaeditor`（以及用于能力缓存同步的 `com.miui.gallery`）

### 已解锁功能

| 分类 | 功能说明 | Hook 目标（`2.10.43.3.6-global`） |
| :--- | :--- | :--- |
| **经典徕卡滤镜** | 图片与视频编辑均解锁 6 款经典徕卡滤镜 | `bm.a.c()` → `true` |
| **调色盘** | 滤镜 V2 / `ColorCardView` 调色盘设备白名单 | `tm.p.b(ex.a.d)` → `true` |
| **云端滤镜白名单** | 移除图片与视频云端滤镜的机型白名单/黑名单限制 | `w30.d.<init>`、`ri0.d.<init>` → `["*"]` / `[]` |
| **水印 / 画框** | 绕过分类/机型/地区/时间筛选及徕卡照片 EXIF 校验 | `ta0.x0.a`、`ta0.e1.a`、`kx.a.a` |
| **11 项调节** | 保留 HSL、色彩分离、曲线、降噪、色散、颗粒、自动调节等 | `q00.{w1,y1,z1,a2,b2,c2,q1,r1,s1,t1,x1}.test()` → `false` |
| **本地 AI 入口** | `AUTO_ENHANCE`、AI 菜单路径、证件照入口及 10 项模型目录标记 | `dx.f.a`、`dx.g.c`、`dx.j.a`、`es.j.<init>` |

### 已移除 / 未改动项
- **已移除无效云端 AI hook**（EEA 国际版 `j1.a() == false` 不可用）：`dx.a.a`（图生视频/运镜）、`dx.h0.a`（`VIRTUALIZATION` / AI 形象）、`dx.k.a`（`DEBLUR`）。
- **原生「AI 超清」（`dx.o.b`）：** 未改动（使用人数较多提示来自云端限制）。
- **「徕卡一瞬」：** [`LeicaEditorHook.java`](src/com/local/leicaeditor/LeicaEditorHook.java) 中保留了原有实验性代码（`dx.s.a`、`hookLegendary`、`hookGalleryProvider`、`hookGalleryCapabilityCache`）未作改动，但在非 Ultra / EEA 国际版 `myron` 上不显示入口。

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
adb install --no-incremental -r build/leica-editor-unlock.apk
```

1. 在 LSPosed / Vector 中启用 **Leica Gallery Editor Unlock**。
2. 确认作用域勾选 **`com.miui.mediaeditor`** 与 **`com.miui.gallery`**。
3. 强行停止相册与相册编辑后重新打开：
   ```bash
   adb shell am force-stop com.miui.mediaeditor
   adb shell am force-stop com.miui.gallery
   ```
4. 查看 Xposed 日志中的 `[LeicaEditor]` 标签确认所有 Hook 生效。

### 目录结构

```text
.
├── AndroidManifest.xml           # Xposed 模块元信息与作用域声明
├── assets/xposed_init            # 模块入口类（com.local.leicaeditor.LeicaEditorHook）
├── res/values/arrays.xml         # xposed_scope 作用域数组
├── src/com/local/leicaeditor/
│   └── LeicaEditorHook.java      # Hook 核心逻辑
├── stubs/de/robv/android/xposed/ # 最小编译期 Xposed API 桩文件
├── build.sh                      # 独立构建脚本（javac + d8 + aapt2 + apksigner）
├── LICENSE                       # MIT 协议
└── README.md
```

### 许可协议
[MIT](LICENSE)
