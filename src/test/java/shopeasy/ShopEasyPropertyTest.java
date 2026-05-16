package shopeasy;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;

import static org.assertj.core.api.Assertions.*;

/**
 * Task 4 – Property-Based Testing (Chapter 5)
 *
 * <p>Target classes: {@link PriceCalculator}, {@link ShoppingCart}
 *
 * <p>Using jqwik, define and test at least <strong>3 distinct properties</strong>.
 * You must use at least one custom {@code @Provide} method.
 */
class ShopEasyPropertyTest {

    // -----------------------------------------------------------------------
    // Property 1 – Identity
    //
    // Meaning: Applying 0% discount AND 0% tax must return exactly the base price.
    // Bug class caught: any default discount/tax accidentally applied, off-by-one
    //   in the formula (e.g. multiplying by 0 instead of 1), or wrong base returned.
    // -----------------------------------------------------------------------

    @Property
    void identity_zeroDiscountZeroTax_returnsBasePrice(
            @ForAll @DoubleRange(min = 0, max = 100_000) double base) {

        PriceCalculator calc = new PriceCalculator();
        assertThat(calc.calculate(base, 0.0, 0.0)).isEqualTo(base);
    }

    // -----------------------------------------------------------------------
    // Property 2 – Monotonicity
    //
    // Meaning: For any fixed base price and tax rate, a HIGHER discount rate
    //   must produce a price that is LOWER OR EQUAL — never higher.
    // Bug class caught: sign errors (e.g. adding instead of subtracting discount),
    //   discount applied in wrong direction, or discount/tax order swapped.
    // -----------------------------------------------------------------------

    @Property
    void monotonicity_higherDiscountNeverIncreasesPrice(
            @ForAll @DoubleRange(min = 0, max = 100_000) double base,
            @ForAll @DoubleRange(min = 0, max = 100) double discount1,
            @ForAll @DoubleRange(min = 0, max = 100) double discount2,
            @ForAll @DoubleRange(min = 0, max = 100) double tax) {

        double low  = Math.min(discount1, discount2);
        double high = Math.max(discount1, discount2);

        PriceCalculator calc = new PriceCalculator();
        double priceWithLowDiscount  = calc.calculate(base, low,  tax);
        double priceWithHighDiscount = calc.calculate(base, high, tax);

        assertThat(priceWithHighDiscount)
                .isLessThanOrEqualTo(priceWithLowDiscount + 1e-9); // tolerance for floating-point
    }

    // -----------------------------------------------------------------------
    // Property 3 – Boundedness
    //
    // Meaning: The final price must always be:
    //   (a) >= 0            — you never earn money by buying something
    //   (b) <= base * (1 + taxRate/100)   — the tax-inflated price with no discount
    //       is the theoretical maximum possible output.
    // Bug class caught: negative prices from extreme combinations, overflow, or
    //   formulas that allow tax to exceed its upper bound.
    // -----------------------------------------------------------------------

    @Property
    void boundedness_resultAlwaysInValidRange(
            @ForAll @DoubleRange(min = 0, max = 100_000) double base,
            @ForAll @DoubleRange(min = 0, max = 100) double discount,
            @ForAll @DoubleRange(min = 0, max = 100) double tax) {

        PriceCalculator calc = new PriceCalculator();
        double result = calc.calculate(base, discount, tax);

        assertThat(result).isGreaterThanOrEqualTo(0.0);
        assertThat(result).isLessThanOrEqualTo(base * (1.0 + tax / 100.0) + 1e-9);
    }

    // -----------------------------------------------------------------------
    // Property 4 – Cart commutativity  (uses custom @Provide)
    //
    // Meaning: Adding product A then product B to a ShoppingCart must yield
    //   the same total as adding B then A. The order of insertion must not
    //   change the cart's final value.
    // Bug class caught: state-dependent pricing bugs, running-sum errors,
    //   item ordering affecting subtotal calculation.
    //
    // NOTE: Products are given fixed, distinct IDs ("P-A" / "P-B") so jqwik
    //   never merges them into a single cart line, keeping the property clean.
    // -----------------------------------------------------------------------

    @Property
    void cartCommutativity_insertionOrderDoesNotAffectTotal(
            @ForAll("validProduct") Product template1,
            @ForAll("validProduct") Product template2,
            @ForAll @IntRange(min = 1, max = 100) int qtyA,
            @ForAll @IntRange(min = 1, max = 100) int qtyB) {

        // Pin distinct IDs so the two products are always separate cart lines
        Product productA = new Product("P-A", template1.getName(),
                template1.getUnitPrice(), template1.getStockQuantity());
        Product productB = new Product("P-B", template2.getName(),
                template2.getUnitPrice(), template2.getStockQuantity());

        ShoppingCart cart1 = new ShoppingCart();
        cart1.addItem(productA, qtyA);
        cart1.addItem(productB, qtyB);

        ShoppingCart cart2 = new ShoppingCart();
        cart2.addItem(productB, qtyB);
        cart2.addItem(productA, qtyA);

        assertThat(cart1.total()).isCloseTo(cart2.total(), within(1e-9));
    }

    /**
     * Generates valid {@link Product} instances with random (but legal) field values.
     * Used by the cart-commutativity property above.
     */
    @Provide
    Arbitrary<Product> validProduct() {
        Arbitrary<String> names  = Arbitraries.strings().alpha().ofMinLength(1).ofMaxLength(10);
        Arbitrary<Double> prices = Arbitraries.doubles().between(0.01, 999.99);
        Arbitrary<Integer> stock = Arbitraries.integers().between(1, 500);

        return Combinators.combine(names, prices, stock)
                .as((name, price, qty) -> new Product("P-" + name, name, price, qty));
    }
}
