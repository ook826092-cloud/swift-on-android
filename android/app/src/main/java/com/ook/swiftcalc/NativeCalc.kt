package com.ook.swiftcalc

/**
 * Swift 核心库的 Kotlin 门面。
 *
 * 下面每一个 external 方法，在 `libSwiftCalcCore.so` 里都有一个同名同签名的
 * Swift 函数接着（见 swift/Sources/SwiftCalcCore/JNI.swift）：
 *
 *   Kotlin 侧                                 Swift 侧
 *   ------------------------------------------------------------------
 *   NativeCalc.evaluate(a, b, op): Double  →  Java_com_ook_swiftcalc_NativeCalc_evaluate
 *   NativeCalc.engineVersion(): Int        →  Java_com_ook_swiftcalc_NativeCalc_engineVersion
 *
 * 也就是说：按下等号之后，真正的四则运算在 Swift 编译出来的机器码里跑，
 * Kotlin 只负责把数字递过去、把结果贴到界面上。
 */
object NativeCalc {

    init {
        System.loadLibrary("SwiftCalcCore")
    }

    /**
     * 四则运算。
     * @param op 0=加 1=减 2=乘 3=除，和 Swift 的 Calculator.Op 对齐
     */
    external fun evaluate(a: Double, b: Double, op: Int): Double

    /**
     * Swift 引擎版本，编码方式是 主版本*100+次版本，比如 6.3 → 603。
     */
    external fun engineVersion(): Int
}
