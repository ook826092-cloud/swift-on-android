// swift-tools-version:6.0
import PackageDescription

let package = Package(
    name: "SwiftCalcCore",
    products: [
        // 动态库产物是 libSwiftCalcCore.so，安卓侧 System.loadLibrary("SwiftCalcCore") 直接加载
        .library(
            name: "SwiftCalcCore",
            type: .dynamic,
            targets: ["SwiftCalcCore"]
        )
    ],
    targets: [
        .target(
            name: "SwiftCalcCore",
            swiftSettings: [
                .unsafeFlags(["-Onone"], .when(configuration: .debug))
            ]
        ),
        .testTarget(
            name: "SwiftCalcCoreTests",
            dependencies: ["SwiftCalcCore"]
        )
    ]
)
