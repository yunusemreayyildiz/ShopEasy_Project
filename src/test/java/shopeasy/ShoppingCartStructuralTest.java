package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

import java.util.List;

/**
 * Task 2 – Structural Testing &amp; Code Coverage (Chapter 3)
 *
 * <p>
 * Target class: {@link ShoppingCart}
 *
 * <h3>Workflow</h3>
 * <ol>
 * <li>Write an initial test suite based on the specification (Javadoc of
 * ShoppingCart).</li>
 * <li>Run {@code mvn test} to generate the JaCoCo report:
 * 
 * <pre>
 * target / site / jacoco / index.html
 * </pre>
 * 
 * </li>
 * <li>Open the report, navigate to {@code ShoppingCart}, and identify uncovered
 * branches.</li>
 * <li>Add tests specifically to cover those branches until branch coverage
 * &gt;= 80%.</li>
 * <li>Take a screenshot of the final JaCoCo summary and put it in
 * {@code report/jacoco-screenshot.png}.</li>
 * </ol>
 *
 * <h3>Branches to think about</h3>
 * <ul>
 * <li>{@code addItem}: product already in cart vs. new product</li>
 * <li>{@code removeItem}: product found vs. not found in cart</li>
 * <li>{@code updateQuantity}: product found vs. not found, quantity valid vs.
 * invalid</li>
 * <li>{@code applyDiscount}: zero discount, positive discount</li>
 * <li>{@code total}: empty cart vs. non-empty cart</li>
 * </ul>
 *
 * <h3>Bonus (PIT Mutation Testing)</h3>
 * Run: {@code mvn org.pitest:pitest-maven:mutationCoverage}
 * <br>
 * Examine the HTML report in {@code target/pit-reports/}. Find two surviving
 * mutants,
 * explain why each survived, and describe a test that would kill it. Add this
 * analysis
 * to your reflection report.
 */
class ShoppingCartStructuralTest {

    private ShoppingCart cart;
    private Product apple;
    private Product banana;

    @BeforeEach
    void setUp() {
        cart = new ShoppingCart();
        apple = new Product("P001", "Apple", 1.50, 100);
        banana = new Product("P002", "Banana", 0.80, 50);
    }

    // -----------------------------------------------------------------------
    // TODO: Write your tests below.
    //
    // Start with happy-path tests, then add tests that target specific branches.
    //
    // HINT: Run `mvn test` after every few tests to see coverage progress.
    // -----------------------------------------------------------------------
    @Test
    void addingNewProduct() {
        cart.addItem(apple, 3);
        assertThat(cart.total()).isEqualTo(4.50);
    }

    @Test
    void addingExistingProduct() {
        cart.addItem(banana, 2);
        cart.addItem(banana, 3);
        assertThat(cart.total()).isEqualTo(4.00);
    }

    @Test
    void removingExistingProduct() {
        cart.addItem(apple, 5);
        cart.removeItem("P001");
        assertThat(cart.total()).isEqualTo(0.0);
    }

    @Test
    void removingNonExistingProduct() {
        cart.addItem(apple, 2);
        cart.removeItem("P999"); // Non-existing product ID
        assertThat(cart.total()).isEqualTo(3.0); // Total should remain unchanged
    }

    @Test
    void updatingQuantityOfExistingProduct() {
        cart.addItem(banana, 4);
        cart.updateQuantity("P002", 10);
        assertThat(cart.total()).isEqualTo(8.0); // 10 bananas at 0.80 each
    }

    @Test
    void updatingQuantityOfNonExistingProduct() {
        cart.addItem(apple, 1);
        assertThatThrownBy(() -> cart.updateQuantity("P999", 5))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void updatingQuantityToInvalidValue() {
        cart.addItem(apple, 1);
        assertThatThrownBy(() -> cart.updateQuantity("P001", 0)) // Quantity must be > 0
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void applyFullDiscount() {
        cart.addItem(apple, 2);
        double discountedTotal = cart.applyDiscount(100.0); // 100% discount
        assertThat(discountedTotal).isEqualTo(0.0); // Total should be zero after full discount
    }

    @Test
    void applyZeroDiscount() {
        cart.addItem(apple, 2);
        cart.applyDiscount(0.0);
        assertThat(cart.total()).isEqualTo(3.0); // No discount applied
    }

    @Test
    void applyPositiveDiscount() {
        cart.addItem(apple, 4); // Total = 6.0
        double discountedTotal = cart.applyDiscount(25.0); // 25% discount
        assertThat(discountedTotal).isEqualTo(4.5); // 6.0 - 25% = 4.5
    }

    @Test
    void totalOfEmptyCart() {
        assertThat(cart.total()).isEqualTo(0.0);
    }

    @Test
    void totalOfNonEmptyCart() {
        cart.addItem(apple, 3); // 4.5
        cart.addItem(banana, 5); // 4.0
        assertThat(cart.total()).isEqualTo(8.5);
    }

    @Test
    void clearingCart() {
        cart.addItem(apple, 2);
        cart.addItem(banana, 3);
        cart.clear();
        assertThat(cart.total()).isEqualTo(0.0); // Cart should be empty after clearing
    }

    @Test
    void itemCount() {
        cart.addItem(apple, 2);
        cart.addItem(banana, 3);
        assertThat(cart.itemCount()).isEqualTo(2); // Total number of distinct items in cart
    }

    @Test
    void testToString() {
        // Arrange: Add an item to the cart to ensure it's not empty
        cart.addItem(apple, 2); // items=1, total=3.00
        String result = cart.toString();
        assertThat(result)
                .contains("ShoppingCart")
                .contains("items=1")
                .contains("3");
    }

    @Test
    void getItemsReturnsUnmodifiableList() {
        cart.addItem(apple, 1);
        assertThatThrownBy(() -> cart.getItems().add(new CartItem(banana, 1)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void getItemsReturnsCorrectContent() {
        cart.addItem(apple, 1);
        List<CartItem> result = cart.getItems();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getProduct().getId()).isEqualTo("P001");
    }

    // -----------------------------------------------------------------------
    // PIT Mutation Testing – Bonus Task 2
    //
    // The three tests below each kill one surviving "changed conditional
    // boundary" mutant that the tests above missed.
    // -----------------------------------------------------------------------

    /**
     * Kills Mutant 1 — ShoppingCart.updateQuantity: {@code quantity <= 0} mutated
     * to {@code quantity < 0}.
    **/
    @Test
    void updateQuantity_zeroQuantityNonExistentProduct_throwsQuantityError() {
        assertThatThrownBy(() -> cart.updateQuantity("P999", 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Quantity must be > 0");
    }

    /**
     * Kills Mutant 2 — CartItem constructor: {@code quantity <= 0} mutated to
     * {@code quantity < 0}.
     */
    @Test
    void cartItemConstructor_zeroQuantity_throwsException() {
        assertThatThrownBy(() -> new CartItem(apple, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Kills Mutant 3 — CartItem.setQuantity: {@code quantity <= 0} mutated to
     * {@code quantity < 0}.
     *
     * <p>How to kill it: call setQuantity(0) directly on a CartItem instance.
     */
    @Test
    void cartItemSetQuantity_zeroQuantity_throwsException() {
        CartItem item = new CartItem(apple, 5);
        assertThatThrownBy(() -> item.setQuantity(0))
                .isInstanceOf(IllegalArgumentException.class);
    }

}
