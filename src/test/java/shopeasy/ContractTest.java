package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * Task 3 – Design by Contract (Chapter 4)
 *
 * <p>This task has two parts:
 *
 * <h3>Part A – Add contracts to production code</h3>
 * Open {@link ShoppingCart} and {@link PriceCalculator} and add {@code assert}
 * statements for the pre-conditions and post-conditions described in their Javadoc.
 * Note: assertions are enabled via {@code -ea} in Maven Surefire (already configured
 * in {@code pom.xml}).
 *
 * <p>Contracts to implement:
 * <ul>
 *   <li><b>ShoppingCart.addItem</b>: pre — {@code product != null}, {@code quantity > 0};
 *       post — {@code itemCount()} increased or product quantity updated.</li>
 *   <li><b>ShoppingCart.applyDiscount</b>: pre — {@code 0 <= discountRate <= 100};
 *       post — result &lt;= {@code total()} when {@code discountRate > 0}.</li>
 *   <li><b>PriceCalculator.calculate</b>: pre — {@code basePrice >= 0},
 *       {@code 0 <= discountRate <= 100}, {@code 0 <= taxRate <= 100};
 *       post — result {@code >= 0}.</li>
 *   <li><b>ShoppingCart invariant</b>: {@code total() >= 0} after any operation.</li>
 * </ul>
 *
 * <h3>Part B – Write contract tests</h3>
 * Write tests below that:
 * <ol>
 *   <li>Verify contracts hold for valid inputs (positive tests).</li>
 *   <li>Verify contracts are violated ({@code AssertionError}) for invalid inputs (negative tests).</li>
 * </ol>
 *
 * <p>Use {@code assertThatThrownBy(...).isInstanceOf(AssertionError.class)} to test violations.
 */
class ContractTest {

    private ShoppingCart cart;
    private PriceCalculator calculator;
    private Product product;

    @BeforeEach
    void setUp() {
        cart       = new ShoppingCart();
        calculator = new PriceCalculator();
        product    = new Product("P001", "Widget", 10.0, 50);
    }

    // -----------------------------------------------------------------------
    // TODO: Write your contract tests below.
    //
    // EXAMPLE — pre-condition violation (fill in the correct assertion):
    //
    // @Test
    // void addItem_nullProduct_shouldViolatePreCondition() {
    //     assertThatThrownBy(() -> cart.addItem(null, 1))
    //             .isInstanceOf(AssertionError.class);
    // }
    //
    // EXAMPLE — pre-condition holds (valid input):
    //
    // @Test
    // void addItem_validInput_shouldNotThrow() {
    //     assertThatCode(() -> cart.addItem(product, 3)).doesNotThrowAnyException();
    // }
    // -----------------------------------------------------------------------
    
    
    //preconditions of addItem
    @Test
    void addItem_nullProduct_shouldViolatePreCondition() {
        assertThatThrownBy(() -> cart.addItem(null, 1))
                .isInstanceOf(AssertionError.class);    
    }
    @Test
    void addItem_quantityZero_shouldViolatePreCondition() {
        assertThatThrownBy(() -> cart.addItem(product, 0))
                .isInstanceOf(AssertionError.class);    
    }
    //postconditions of addItem
    @Test
    void addItem_validInput_shouldNotThrow() {
        assertThatCode(() -> cart.addItem(product, 3)).doesNotThrowAnyException();
        assertThat(cart.total()).isEqualTo(30.0);
    }
    @Test 
    void addItem_cartShouldContainProductAfterAdding() {
        cart.addItem(product, 2);
        assertThat(cart.total()).isEqualTo(20.0);
    }
    //preconditions of applyDiscount
    @Test
    void applyDiscount_invalidRate_shouldViolatePreCondition() {
        assertThatThrownBy(() -> cart.applyDiscount(-5))
                .isInstanceOf(AssertionError.class);
        assertThatThrownBy(() -> cart.applyDiscount(150))
                .isInstanceOf(AssertionError.class);
    }
    //postconditions of applyDiscount
    @Test
    void applyDiscount_validRate_shouldNotThrow() {
        cart.addItem(product, 5); // Total = 50.0
        assertThatCode(() -> cart.applyDiscount(10)).doesNotThrowAnyException();
        assertThat(cart.applyDiscount(10)).isEqualTo(45.0); // 10% discount on 50.0 should yield 45.0
    }
    // preconditions of calculate
    @Test
    void calculate_invalidBasePrice_shouldViolatePreCondition() {
        assertThatThrownBy(() -> calculator.calculate(-10, 10, 10))
                .isInstanceOf(AssertionError.class);    
    }
    @Test
    void calculate_invalidDiscountRate_shouldViolatePreCondition() {
        assertThatThrownBy(() -> calculator.calculate(100, -5, 10))
                .isInstanceOf(AssertionError.class);
        assertThatThrownBy(() -> calculator.calculate(100, 150, 10))
                .isInstanceOf(AssertionError.class);        

    }
    @Test
    void calculate_invalidTaxRate_shouldViolatePreCondition() {
        assertThatThrownBy(() -> calculator.calculate(100, 10, -5))
                .isInstanceOf(AssertionError.class);
        assertThatThrownBy(() -> calculator.calculate(100, 10, 150))
                .isInstanceOf(AssertionError.class);    
    }
    // postconditions of calculate
    @Test
    void calculate_validInputs_shouldNotThrow() {
        assertThatCode(() -> calculator.calculate(100, 10, 10)).doesNotThrowAnyException();
        assertThat(calculator.calculate(100, 10, 10)).isEqualTo(99.0); // (100 - 10%) + 10% tax on discounted price = 99.0
    }
    @Test
    void calculate_resultShouldBeNonNegative() {
        double result = calculator.calculate(100, 50, 50); // This should yield 25.0, which is >= 0
        assertThat(result).isGreaterThanOrEqualTo(0.0);
    }

    // invariant: total() >= 0 after any operation
    @Test
    void invariant_totalAlwaysNonNegativeAfterAddItem() {
        cart.addItem(product, 3);
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }

    @Test
    void invariant_totalAlwaysNonNegativeAfterRemoveItem() {
        cart.addItem(product, 3);
        cart.removeItem("P001");
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }

    @Test
    void invariant_totalAlwaysNonNegativeAfterApplyDiscount() {
        cart.addItem(product, 2);
        cart.applyDiscount(50);
        assertThat(cart.total()).isGreaterThanOrEqualTo(0.0);
    }

}
