# Swift 能不能写安卓？能。这个仓库就是证据

一句话：**Swift 写的业务逻辑，被交叉编译成安卓能加载的 `.so`，由 Kotlin + Jetpack Compose 的界面直接调用。全程不碰 Xcode，不需要 Mac，GitHub Actions 上一条流水线直接出 APK。**

不是套壳，不是把 Swift 翻译成 Kotlin，不是 WebView。装到手机上跑起来，按等号那一瞬间执行的机器码，就是 `swiftc` 编出来的。

---

## 目录

```
swift/                             ← 纯 Swift，业务逻辑在这
├── Package.swift                    产物声明成动态库，得到 libSwiftCalcCore.so
├── Sources/SwiftCalcCore/
│   ├── Calculator.swift              四则运算本体
│   └── JNI.swift                     @_cdecl 导出，让 JVM 找得到
└── Tests/SwiftCalcCoreTests/         纯 Swift 单测，Linux 上直接能跑

android/                           ← 安卓壳，界面在这
└── app/src/main/
    ├── java/com/ook/swiftcalc/
    │   ├── NativeCalc.kt             external 方法，一行 JNI 声明
    │   ├── MainActivity.kt           入口
    │   └── ui/CalculatorScreen.kt    Jetpack Compose 画的算术器
    └── jniLibs/arm64-v8a/            CI 把编好的 .so 拷到这里

.github/workflows/build.yml         ← 交叉编译 → 塞进 APK → 传 artifact
```

---

## 为什么大多数人以为「Swift 不能写安卓」

因为把两件事混成了一件：

| | 能不能 | 靠什么 |
|---|---|---|
| **Swift 这门语言**跑在安卓上 | ✅ 官方支持 | Swift.org 的 Swift SDK for Android |
| **SwiftUI 这套界面框架**跑在安卓上 | ❌ 官方不支持 | 只能靠 Skip 这类第三方桥接 |

SwiftUI 是苹果的闭源框架，底下压着 UIKit 和 Core Animation，官方 SDK 里根本没有这个模块，所以它出不了安卓包。但这跟「Swift 语言」没有半毛钱关系——**语言本身早就能编到安卓了，而且是 swift.org 官方在做，不是野路子。**

这个仓库验证的是第一行：**业务逻辑用 Swift 写，界面用安卓原生的写，两者通过 JNI 接起来，能不能真的跑起来。**

答案是能。

---

## 三层怎么接起来的

```
┌──────────────────────────────────────────┐
│  Jetpack Compose 界面（Kotlin）           │  ← 安卓原生，想怎么画怎么画
│  CalculatorScreen.kt                     │
└────────────────┬─────────────────────────┘
                 │  NativeCalc.evaluate(2.0, 3.0, 0)
                 ▼
┌──────────────────────────────────────────┐
│  JNI 边界                                 │
│  Kotlin: external fun evaluate(...)       │
│  Swift:  @_cdecl("Java_com_ook_..._evaluate") │
└────────────────┬─────────────────────────┘
                 │  同一块内存里的函数调用，没有序列化、没有跨进程
                 ▼
┌──────────────────────────────────────────┐
│  Swift 核心库（libSwiftCalcCore.so）       │  ← swiftc 编出来的 aarch64 机器码
│  Calculator.swift                        │
└──────────────────────────────────────────┘
```

接缝只有这十几行：

```swift
// Swift 侧：用 @_cdecl 把函数按 C 调用约定导出成 .so 的可见符号
@_cdecl("Java_com_ook_swiftcalc_NativeCalc_evaluate")
public func Java_com_ook_swiftcalc_NativeCalc_evaluate(
    _ env: UnsafeMutableRawPointer?,   // JNIEnv*
    _ thiz: UnsafeMutableRawPointer?,  // jobject，Kotlin object 的实例
    _ a: Double,                       // jdouble
    _ b: Double,
    _ op: Int32                        // jint
) -> Double {
    Calculator.evaluate(a: a, b: b, op: op)
}
```

```kotlin
// Kotlin 侧：声明成 external，方法名和包名对上，JVM 自己会去找符号
object NativeCalc {
    init { System.loadLibrary("SwiftCalcCore") }

    external fun evaluate(a: Double, b: Double, op: Int): Double
    external fun engineVersion(): Int
}
```

JNI 的函数名规则是死的：`Java_` + 包名下划线化 + `_` + 类名 + `_` + 方法名。名字对上，符号在，就能调。名字错一个字，`UnsatisfiedLinkError`。

---

## 构建链路：一台 Mac 都不用

很多人以为搞 iOS 那套必须买 Mac。这个仓库全程跑在 `ubuntu-latest` 上，三样东西凑齐就行：

1. **Swift 工具链**（Linux 版）——从 swift.org 下
2. **Android NDK**——交叉编译要用的头文件和链接器
3. **Swift SDK for Android**——补上安卓那套 target triple 和系统库

齐了之后就是一条命令：

```bash
swift build \
  --package-path swift \
  --swift-sdk aarch64-unknown-linux-android28 \
  -c release \
  --static-swift-stdlib
```

`aarch64-unknown-linux-android28` 这个三元组的意思是：ARM64 架构 / Linux 内核 / 安卓 API 28 起步。`--static-swift-stdlib` 把 Swift 运行时静态链进 `.so`，这样手机上没有 Swift 运行时也能跑。

产出的 `libSwiftCalcCore.so` 塞进 `jniLibs/arm64-v8a/`，Gradle 打包时自动收进 APK。装到手机上，`System.loadLibrary("SwiftCalcCore")` 一调就起来了。

整条流水线在 `.github/workflows/build.yml` 里，push 一次跑一次，产物在 Actions 的 artifact 里。

---

## 自己跑一遍

```bash
git clone https://github.com/ook826092-cloud/swift-on-android.git
cd swift-on-android

# 装工具链（Linux 或 macOS 都行）
curl -O https://download.swift.org/swiftly/linux/swiftly-$(uname -m).tar.gz
tar zxf swiftly-*.tar.gz && ./swiftly init --quiet-shell-followup
swiftly install latest

# 装 Android NDK
curl -O https://dl.google.com/android/repository/android-ndk-r27d-$(uname -s).zip
unzip -q android-ndk-r27d-*.zip
export ANDROID_NDK_HOME=$PWD/android-ndk-r27d

# 装 Swift SDK for Android（版本号和工具链对齐）
swift sdk install \
  https://download.swift.org/swift-6.3-release/android-sdk/swift-6.3-RELEASE/swift-6.3-RELEASE_android.artifactbundle.tar.gz

# 编译
swift build --package-path swift \
  --swift-sdk aarch64-unknown-linux-android28 \
  -c release --static-swift-stdlib

# 打包
cp swift/.build/aarch64-unknown-linux-android28/release/libSwiftCalcCore.so \
   android/app/src/main/jniLibs/arm64-v8a/
cd android && gradle assembleDebug
```

不想折腾本机，直接推 GitHub，Actions 帮你出包。

---

## 怎么确认 Swift 真的在跑，不是 Kotlin 冒充的

界面上那行绿字是 `NativeCalc.engineVersion()` 的返回值，这个数字写死在 `Calculator.swift` 里，只有 Swift 那条路径能拿到它。看到「起于 Swift 6.3 引擎」，就说明 `.so` 加载成功、JNI 通畅、Swift 代码真的在跑。

再硬一点的验证：`readelf -sW libSwiftCalcCore.so | grep NativeCalc`，能看到两个导出符号——这是 ELF 层面的证据，不是界面骗你。

再再硬一点：把 `libSwiftCalcCore.so` 从 APK 里删掉重新签名装上，App 会直接崩在 `System.loadLibrary` 那行，界面都起不来。

---

## 这条路的边界，说清楚

**能做的：**
- 业务逻辑、数据模型、算法、解析器、网络层——纯 Swift 写，编到 `.so`，安卓直接调
- 一套 Swift 代码，iOS 和安卓共用（安卓这边自己写界面）
- 不想碰 Xcode 也能出安卓包

**不能做的：**
- SwiftUI 界面直接出安卓——这个官方真没有，得靠 Skip
- 拿 Swift 写 Activity、写 Compose——JVM 那套东西 Swift 碰不到

所以「Swift 能不能写安卓」这个问题，准确答案是：**语言能，界面框架不能**。而绝大多数人真正想要的是「业务逻辑只写一遍」，这件事现在就能做到。

---

## 下一站

这个仓库只验证了「Swift 能跑」，界面是老老实实用 Compose 写的。

下一步要验证的是 **Skip**：同一套 SwiftUI 代码，iOS 上跑原生 SwiftUI，安卓上编译成真正的 Jetpack Compose，两边都不是套壳。那时候连界面都只用写一遍了。

但那是第二步。第一步先站稳：**Swift 在安卓上，是真能跑的。**

---

## 许可

MIT
