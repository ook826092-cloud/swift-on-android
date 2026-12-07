// 注意：这里刻意不 import Foundation。
// 安卓上 Foundation 是以动态库形式提供的，静态链接会找不到 libCoreFoundation，
// 而这个算术核心只需要 Swift 标准库，没必要把 Foundation 拖进来。

/// 算术核心，纯 Swift 实现。
///
/// 这个类型会被交叉编译成安卓的 `libSwiftCalcCore.so`，
/// 界面层（Jetpack Compose）通过 JNI 调进来，一行 Swift 都不会被翻译成 Java/Kotlin。
public enum Calculator {

    /// 运算符编号，和 Kotlin 侧的数字一一对应
    public enum Op: Int32, Sendable {
        case add = 0
        case subtract = 1
        case multiply = 2
        case divide = 3
    }

    /// 四则运算。除零返回 `.nan`，由界面自己决定怎么显示。
    public static func evaluate(a: Double, b: Double, op: Int32) -> Double {
        guard let operation = Op(rawValue: op) else { return .nan }
        switch operation {
        case .add:
            return a + b
        case .subtract:
            return a - b
        case .multiply:
            return a * b
        case .divide:
            return b == 0 ? .nan : a / b
        }
    }

    /// 引擎版本，按 `主版本 * 100 + 次版本` 编码。
    ///
    /// 界面会把它显示出来——看到 `起于 Swift 6.3` 那行字，
    /// 就说明这段数字确实是 swiftc 编出来的机器码在算，不是 Kotlin 冒充的。
    public static let engineVersion: Int32 = 6 * 100 + 3

    /// 引擎自我介绍。这是 Swift 侧的字符串，经过 JNI 转成 Java String 交给界面。
    public static let engineName: String = "Swift \(engineVersion / 100).\(engineVersion % 100)"
}
