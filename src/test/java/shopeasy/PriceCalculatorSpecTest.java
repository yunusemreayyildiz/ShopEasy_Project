package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.*;

/**
 * Task 1 – Specification-Based Testing (Chapter 2)
 *
 * <p>
 * Target class: {@link PriceCalculator}
 *
 * <p>
 * Your goal is to test
 * {@code PriceCalculator.calculate(basePrice, discountRate, taxRate)}
 * using the domain testing technique from Chapter 2:
 * <ol>
 * <li>Identify equivalence partitions for each input dimension.</li>
 * <li>Identify boundary values between partitions (on-point / off-point).</li>
 * <li>Write at least 10 meaningful test cases that cover both partitions and
 * boundaries.</li>
 * <li>Use {@code @ParameterizedTest} with {@code @CsvSource} for tests that
 * share structure.</li>
 * <li>Add a comment above each test method explaining which partition or
 * boundary it covers.</li>
 * </ol>
 *
 * <h3>Input dimensions to consider</h3>
 * <ul>
 * <li><b>basePrice</b> – zero, positive, very large</li>
 * <li><b>discountRate</b> – 0 (no discount), (0,100) typical, 100 (full
 * discount)</li>
 * <li><b>taxRate</b> – 0 (no tax), (0,100) typical, 100 (100% tax)</li>
 * </ul>
 */
class PriceCalculatorSpecTest {

    private PriceCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new PriceCalculator();
    }

    /** Partition: zero base price — result must always be 0 regardless of rates */
    @Test
    void zeroPriceAlwaysReturnsZero() {
        assertThat(calculator.calculate(0, 20, 10)).isEqualTo(0.0);
    }

    /** Partition: typical values — discountRate and taxRate within normal ranges */
    @ParameterizedTest(name = "base={0}, disc={1}%, tax={2}% => {3}")
    @CsvSource({
            "100.0, 10.0, 20.0, 108.0", // base price ,normal discount and tax (100.0 - (100.0 * 0.1)) *1.2 = 108.0
            "200.0,  0.0, 10.0, 220.0", // no discount, normal tax
            "50.0,  10.0,  0.0, 45.0", // normal discount, no tax
            "1000.0, 100.0, 15.0, 0.0", // full discount, normal tax
            "100.0, 0.0, 0.0, 100.0", // no discount, no tax
    })
    void typicalValues(double base, double disc, double tax, double expected) {
        double result = calculator.calculate(base, disc, tax);
        assertThat(result).isCloseTo(expected, within(0.001));
    }

    /**
     * Boundary: discountRate - On-point & Off-point
     * scale is 0 to 100, so we test at 0%, just above 0%, just below 100%, and at
     * 100% to cover boundaries.
     **/
    @ParameterizedTest
    @CsvSource({
            "100.0, 0.0, 0.0, 100.0", // On-point: 0% discount
            "100.0, 0.01, 0.0, 99.99", // Off-point: 0.01% discount
            "100.0, 99.99, 0.0, 0.01", // Off-point: 99.99% discount
            "100.0, 100.0, 0.0, 0.0" // On-point: 100% discount
    })
    void discountRateBoundaries(double base, double disc, double tax, double expected) {
        assertThat(calculator.calculate(base, disc, tax)).isCloseTo(expected, within(0.001));
    }

    /**  
     * Boundary: basePrice - Off-points near zero 
     **/
    @ParameterizedTest
    @CsvSource({
            "0.0, 10.0, 10.0, 0.0", // on-point
            "0.01, 10.0, 10.0, 0.0099", // off-point
    })
    void basePriceBoundaries(double base, double disc, double tax, double expected) {
        assertThat(calculator.calculate(base, disc, tax)).isCloseTo(expected, within(0.001));
    }

    @Test
    void taxRateUpperBoundary() {
        double result = calculator.calculate(100, 0, 100);// 100% tax should be double the base price
        assertThat(result).isEqualTo(200.0);
    }

    /**
     * Partition: invalid inputs — each violates a pre-condition and must throw AssertionError
     * (Task 3 assert statements are active via -ea; IllegalArgumentException is NOT expected).
     */
    @ParameterizedTest(name = "base={0}, disc={1}%, tax={2}% => AssertionError")
    @CsvSource({
            "-100.0, 10.0, 20.0", // negative base price
            "100.0, -10.0, 20.0", // negative discount rate
            "100.0, 10.0, -20.0", // negative tax rate
            "100.0, 150.0, 10.0", // discount rate > 100
            "100.0, 10.0, 150.0"  // tax rate > 100
    })
    void invalidInputs_shouldViolatePreCondition(double base, double disc, double tax) {
        assertThatThrownBy(() -> calculator.calculate(base, disc, tax))
                .isInstanceOf(AssertionError.class);
    }
    /**
     * Boundary: taxRate — on-points (0%, 100%) and off-points just inside the valid range
     */
    @ParameterizedTest
    @CsvSource({
            "100.0, 0.0, 0.0,   100.0",   // on-point: 0% tax
            "100.0, 0.0, 0.01,  100.01",  // off-point: just above 0%
            "100.0, 0.0, 99.99, 199.99",  // off-point: just below 100%
            "100.0, 0.0, 100.0, 200.0"    // on-point: 100% tax
    })
    void taxRateBoundaries(double base, double disc, double tax, double expected) {
        assertThat(calculator.calculate(base, disc, tax)).isCloseTo(expected, within(0.001));
    }

    /** 
     * Partition: Very large base price to check for precision/overflow issues 
     **/
    @Test
    void veryLargeBasePrice() {
        double base = 1_000_000.0;
        double expected = 1_080_000.0; // %10 discount, %20 tax assumption (1M * 0.9 * 1.2)
        assertThat(calculator.calculate(base, 10.0, 20.0))
                .isCloseTo(expected, within(0.001));
    }

    /**
     * Edge case: full discount with full tax still results in zero.
     **/
    @Test
    void fullDiscountWithFullTaxStillReturnsZero() {
        assertThat(calculator.calculate(100, 100, 100))
                .isCloseTo(0.0, within(0.001));
    }

}
