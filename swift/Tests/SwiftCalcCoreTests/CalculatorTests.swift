import XCTest
@testable import SwiftCalcCore

final class CalculatorTests: XCTestCase {

    func testAdd() {
        XCTAssertEqual(Calculator.evaluate(a: 2, b: 3, op: Calculator.Op.add.rawValue), 5, accuracy: 0.000001)
    }

    func testSubtract() {
        XCTAssertEqual(Calculator.evaluate(a: 10, b: 4, op: Calculator.Op.subtract.rawValue), 6, accuracy: 0.000001)
    }

    func testMultiply() {
        XCTAssertEqual(Calculator.evaluate(a: 1234, b: 5678, op: Calculator.Op.multiply.rawValue), 7006652, accuracy: 0.000001)
    }

    func testDivide() {
        XCTAssertEqual(Calculator.evaluate(a: 9, b: 3, op: Calculator.Op.divide.rawValue), 3, accuracy: 0.000001)
    }

    func testDivideByZeroReturnsNaN() {
        XCTAssertTrue(Calculator.evaluate(a: 1, b: 0, op: Calculator.Op.divide.rawValue).isNaN)
    }

    func testUnknownOpReturnsNaN() {
        XCTAssertTrue(Calculator.evaluate(a: 1, b: 1, op: 99).isNaN)
    }

    func testEngineVersion() {
        XCTAssertEqual(Calculator.engineVersion, 603)
    }
}
