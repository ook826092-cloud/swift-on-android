// 同样不 import Foundation：JNI 这层只用到指针和整型，标准库足够。

// MARK: - JNI 导出层
//
// JNI 的函数名规则是死的：
//   Java_<包名用下划线连接>_<类名>_<方法名>
//
// 安卓侧是 com.ook.swiftcalc.NativeCalc.evaluate，
// 所以导出名就是 Java_com_ook_swiftcalc_NativeCalc_evaluate。
//
// `@_cdecl` 的作用是把 Swift 函数按 C 调用约定导出成 .so 里的可见符号，
// 参数类型必须是 JNI 认得的：jobject 用指针，jdouble 就是 double，jint 就是 Int32。
//
// 注意第二个参数：Kotlin 的 `object` 里 external 方法属于实例方法，
// JNI 传进来的是这个单例对象的 jobject；如果是 static 方法传的才是 jclass。
// 两者在 Swift 侧都只是一个指针，不需要真去访问，所以统一接 UnsafeMutableRawPointer?。

@_cdecl("Java_com_ook_swiftcalc_NativeCalc_evaluate")
public func Java_com_ook_swiftcalc_NativeCalc_evaluate(
    _ env: UnsafeMutableRawPointer?,
    _ thiz: UnsafeMutableRawPointer?,
    _ a: Double,
    _ b: Double,
    _ op: Int32
) -> Double {
    Calculator.evaluate(a: a, b: b, op: op)
}

@_cdecl("Java_com_ook_swiftcalc_NativeCalc_engineVersion")
public func Java_com_ook_swiftcalc_NativeCalc_engineVersion(
    _ env: UnsafeMutableRawPointer?,
    _ thiz: UnsafeMutableRawPointer?
) -> Int32 {
    Calculator.engineVersion
}
