# V5 Local Loader

English | [简体中文](README_zh.md)

An offline-focused fork of V5Loader. It removes all official V5 online features, allowing the mod to run exclusively from local sources. Additionally, it adds some new features and bug fixes.

This loader is intended to be used with [V5-Offline](https://github.com/exhaust-pipe/V5-Offline). Since the online features has been removed, you need to [install the scripts manually](#Installation); the loader does not download or update them for you.

## offline update

- No V5 account or vendor authentication.
- No telemetry or vendor data reporting.
- No automatic update downloads.
- Remote image loading is blocked.
- Script output stays on your computer. The read-only console receives output over a one-way pipe, opens no network port and cannot run JS.
- The HUD and menus use Minecraft’s GUI render state, pipelines and textures. No separate graphics library or native renderer is downloaded.

## Supported Minecraft versions

| Component | Version |
| --- | --- |
| Minecraft | 26.2 and 26.3 |
| Fabric Loader | >= 0.19.5 |
| Fabric Language Kotlin | >= 1.13.9+kotlin.2.3.10 |

Fabric API is selected per Minecraft version through Stonecutter.

Minecraft 26.2 and 26.3 can use their built-in Vulkan or OpenGL backend. Install the matching Loader and script files together. The scripts use local PNG icons, including when you select Vulkan.

The `Render2D` drawing API submits GUI elements during extraction. The `NVG` alias forwards these drawing calls to `Render2D`. Direct OpenGL texture IDs, NanoVG frame control and the old picture-in-picture renderer are no longer available. Use a local PNG for custom icons. The bundled OTF font and local GIFs are decoded with Minecraft's LWJGL STB bindings.

The Loader no longer bundles Elementa, UniversalCraft or Vigilance. Scripts can use `Gui`, `Keyboard` and `Config` directly. Update any imports of `gg.essential.*` and pass Minecraft's `PoseStack` to `Render2D.pushMatrix` if an explicit stack is needed.

## Installation

1. Install the mod and the dependencies listed above.
2. Extract the zip file released with [V5-Offline](https://github.com/exhaust-pipe/V5-Offline/releases) as a **folder** directly into `config/ChatTriggers/modules/`. Ensure the folder is named `V5`, resulting in the following structure: `config/ChatTriggers/modules/V5`.
3. Confirm that the directory structure matches the following and that no other version of V5 Loader or ChatTriggers is installed:

Expected layout:

```text
Game directory/
├─ mods/
│  ├─ V5-Offline-<version>-<minecraft>.jar
│  ├─ fabric-api
│  └─ fabric-language-kotlin
└─ config/ChatTriggers/modules/V5/
   ├─ metadata.json
   ├─ loader.js
   ├─ utils/
   └─ assets/
```

## Usage

- `/v5` opens the V5 interface.
- `/ct config` uses Minecraft's widgets and keeps your settings in `config/ChatTriggers.toml`. Enable **Use custom console theme** under **Console** to apply the text and background colors from **Colors**.
- `/ct load` reloads local scripts. Dynamic mixin changes still require a game restart.
- User scripts belong in `config/ChatTriggers/modules/V5Config/UserScripts/`.
- `/ct console` opens a separate window with recent script output. Select text to copy it, or click **Copy** without a selection to copy everything. **Clear** clears the window. Full logs remain in `logs/latest.log` even if the window cannot start.
- Script exceptions and `console.error()` open the console automatically. Consecutive identical errors share a counter. Normal output and warnings stay in the background.
- In `/ct config` → **Console**, use **Open console on error** to control popups and **Clear console on CT load** to clear output on reload. New configurations enable both. Existing configurations keep their saved values. Update the scripts as well so older versions of `loader.js` do not force popups back on.
- Public item/Bazaar data caches are stored under `config/ChatTriggers/modules/V5Config/public-data/` by the matching scripts.

## Building

Requirements: JDK 25, CMake 3.13+, and a C++ toolchain for the target native platform.

### JVM / mod builds

Build one Minecraft version explicitly:

```bash
./gradlew :26.2:build -PreleaseBuild
./gradlew :26.3:build -PreleaseBuild
```

Outputs are written below `versions/<minecraft>/build/libs/` and are named like:

```text
V5-Offline-2.4.0-offline-26.2.jar
V5-Offline-2.4.0-offline-26.3.jar
```

The build resolves dependencies from Maven and Gradle repositories. The only platform-specific native library built by this project is the pathfinder.

### Native Pathfinder JNI

Generated Pathfinder JNI binaries are not stored in Git. A complete distribution contains eight targets.

```text
src/main/resources/assets/v5/natives/
├─ android/arm64/V5PathJNI.so
├─ android/x86_64/V5PathJNI.so
├─ linux/arm64/V5PathJNI.so
├─ linux/x86_64/V5PathJNI.so
├─ macos/arm64/V5PathJNI.dylib
├─ macos/x86_64/V5PathJNI.dylib
├─ windows/arm64/V5PathJNI.dll
└─ windows/x86_64/V5PathJNI.dll
```

Windows uses the static MSVC runtime so the JNI DLL does not require a separately installed Visual C++ Redistributable. Android uses static libc++, targets API 24 or newer, and supports 16 KB memory pages. The Android launcher must provide Java 25, Minecraft’s LWJGL libraries and a compatible graphics backend.

The Windows ARM64 JNI builder uses the runner’s Temurin 21 headers. Each native library receives its JNI interface from the running JVM. Compiling and running the Minecraft mod still requires Java 25.

For local JNI builds, use the same CMake configuration as the Actions builders. On Linux:

```bash
cmake -S NativeSrc -B NativeSrc/build -DCMAKE_BUILD_TYPE=Release
cmake --build NativeSrc/build --config Release --parallel
```

On macOS, also set the target architecture, for example `-DCMAKE_OSX_ARCHITECTURES=arm64 -DCMAKE_OSX_DEPLOYMENT_TARGET=11.0`; use `x86_64` instead when building that target. Linux ARM64 uses the same command on an ARM64 host. On Windows x64 with MSVC (use `-A ARM64` for ARM64):

```powershell
cmake -S NativeSrc -B NativeSrc/build -A x64 -DCMAKE_BUILD_TYPE=Release -DCMAKE_MSVC_RUNTIME_LIBRARY=MultiThreaded -DCMAKE_POLICY_DEFAULT_CMP0091=NEW
cmake --build NativeSrc/build --config Release --parallel
```

Install NDK 27.2.12479018 for the Android build. Use the following configuration for ARM64, or change the ABI to `x86_64`.

```bash
cmake -S NativeSrc -B NativeSrc/build-android \
  -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-24 \
  -DANDROID_STL=c++_static -DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON \
  -DCMAKE_BUILD_TYPE=Release
cmake --build NativeSrc/build-android --config Release --parallel
```

Copy the generated `V5PathJNI` library into its matching path above before running Gradle. Local validation only needs the current platform library. A complete cross-platform JAR requires all eight files. Verify startup, GUI rendering and pathfinding on each target device.

### GitHub Actions

- **Build** publishes one JAR per Minecraft version (26.2 and 26.3). A verified JNI cache hit includes both Windows architectures in the universal JAR. On a cache miss, branch and pull request builds can publish Windows-only JARs as soon as the x64 and ARM64 DLLs are ready, independently of the remaining platforms. Packaging checks native binaries, shaders and embedded dependencies before upload.
- **Native builders**: reusable Linux, macOS, Windows, and Android workflows used by Build and Release. Generated JNI files are never committed back to the repository.
- **Release**: runs only for tag pushes, always rebuilds all JNI targets from source, builds Minecraft 26.2 and 26.3 using the tag as the mod version, and publishes both JARs to the matching GitHub Release.

## Original project

- [V5Loader](https://github.com/V5-Client/V5Loader)
- [V5 scripts](https://github.com/V5-Client/V5)
- [Original documentation](https://rdbt.top/docs/getting-started)

The original project's copyright and GPL-3.0 license are retained. Third-party licenses are listed in [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
