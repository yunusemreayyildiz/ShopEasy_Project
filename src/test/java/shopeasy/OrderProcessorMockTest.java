package shopeasy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Task 5 – Mocks &amp; Stubs (Chapter 6)
 *
 * <p>Target class: {@link OrderProcessor}
 *
 * <p>Both {@link InventoryService} and {@link PaymentGateway} are replaced by
 * Mockito mocks so that {@link OrderProcessor} is tested in complete isolation
 * from any real database or payment provider.
 *
 * <h3>Scenarios covered</h3>
 * <ol>
 *   <li>Happy path — inventory OK, payment OK → Order returned</li>
 *   <li>Inventory failure — isAvailable() false → null, charge never called</li>
 *   <li>Payment failure — inventory OK, charge() false → null</li>
 *   <li>Partial quantity — multi-item cart, second item unavailable → null, no charge</li>
 *   <li>Input validation — null/blank customerId and empty cart → exceptions</li>
 * </ol>
 */
@ExtendWith(MockitoExtension.class)
class OrderProcessorMockTest {

    @Mock
    private InventoryService inventoryService;

    @Mock
    private PaymentGateway paymentGateway;

    // Mockito injects the two mocks above via OrderProcessor's constructor.
    @InjectMocks
    private OrderProcessor orderProcessor;

    private ShoppingCart cart;
    private Product widget;

    @BeforeEach
    void setUp() {
        cart   = new ShoppingCart();
        widget = new Product("P001", "Widget", 25.0, 100);
    }

    // -----------------------------------------------------------------------
    // Scenario 1 – Happy path
    // Inventory available + payment accepted → non-null Order is returned
    // containing the correct customerId, total, and item snapshot.
    // -----------------------------------------------------------------------

    @Test
    void process_inventoryOkAndPaymentOk_returnsOrder() {
        cart.addItem(widget, 2); // total = 50.0

        when(inventoryService.isAvailable(widget, 2)).thenReturn(true);
        when(paymentGateway.charge("customer-1", 50.0)).thenReturn(true);

        Order order = orderProcessor.process("customer-1", cart);

        assertThat(order).isNotNull();
        assertThat(order.getCustomerId()).isEqualTo("customer-1");
        assertThat(order.getTotal()).isEqualTo(50.0);
        assertThat(order.getItems()).hasSize(1);
        assertThat(order.getOrderId()).isNotBlank();

        // verify charge was called exactly once with the right arguments
        verify(paymentGateway).charge("customer-1", 50.0);
    }

    // -----------------------------------------------------------------------
    // Scenario 2 – Inventory failure
    // isAvailable() returns false → process() must return null AND must NEVER
    // attempt to charge the customer (no payment for unavailable goods).
    // -----------------------------------------------------------------------

    @Test
    void process_inventoryUnavailable_returnsNullAndChargeNeverCalled() {
        cart.addItem(widget, 5);

        when(inventoryService.isAvailable(widget, 5)).thenReturn(false);

        Order order = orderProcessor.process("customer-1", cart);

        assertThat(order).isNull();

        // KEY assertion: charge() must not be called when inventory fails
        verify(paymentGateway, never()).charge(anyString(), anyDouble());
    }

    // -----------------------------------------------------------------------
    // Scenario 3 – Payment failure
    // Inventory check passes but the payment gateway rejects the charge →
    // process() must return null (order not created).
    // -----------------------------------------------------------------------

    @Test
    void process_paymentDeclined_returnsNull() {
        cart.addItem(widget, 3); // total = 75.0

        when(inventoryService.isAvailable(widget, 3)).thenReturn(true);
        when(paymentGateway.charge("customer-1", 75.0)).thenReturn(false);

        Order order = orderProcessor.process("customer-1", cart);

        assertThat(order).isNull();

        // charge was attempted but declined — verify the call did happen
        verify(paymentGateway).charge("customer-1", 75.0);
    }

    // -----------------------------------------------------------------------
    // Scenario 4 – Partial quantity (multi-item cart, one item unavailable)
    //
    // Expected behaviour (from OrderProcessor spec): processing stops at the
    // first unavailable item → null is returned, charge is never attempted,
    // and the inventory of the remaining items is NOT checked.
    //
    // Here widget (item1) is available but gadget (item2) is not.
    // -----------------------------------------------------------------------

    @Test
    void process_secondItemUnavailable_returnsNullAndChargeNeverCalled() {
        Product gadget = new Product("P002", "Gadget", 15.0, 50);
        cart.addItem(widget, 2);  // available
        cart.addItem(gadget, 10); // NOT available

        when(inventoryService.isAvailable(widget, 2)).thenReturn(true);
        when(inventoryService.isAvailable(gadget, 10)).thenReturn(false);

        Order order = orderProcessor.process("customer-1", cart);

        assertThat(order).isNull();
        verify(paymentGateway, never()).charge(anyString(), anyDouble());
    }

    // -----------------------------------------------------------------------
    // Scenario 5 – Multi-item happy path
    // All items available + payment OK → Order contains all items with the
    // correct combined total.
    // -----------------------------------------------------------------------

    @Test
    void process_multipleItemsAllAvailable_returnsOrderWithCorrectTotal() {
        Product gadget = new Product("P002", "Gadget", 10.0, 50);
        cart.addItem(widget, 2); // 2 × 25.0 = 50.0
        cart.addItem(gadget, 3); // 3 × 10.0 = 30.0  → total = 80.0

        when(inventoryService.isAvailable(widget, 2)).thenReturn(true);
        when(inventoryService.isAvailable(gadget, 3)).thenReturn(true);
        when(paymentGateway.charge("customer-1", 80.0)).thenReturn(true);

        Order order = orderProcessor.process("customer-1", cart);

        assertThat(order).isNotNull();
        assertThat(order.getTotal()).isEqualTo(80.0);
        assertThat(order.getItems()).hasSize(2);
        verify(inventoryService).isAvailable(widget, 2);
        verify(inventoryService).isAvailable(gadget, 3);
    }

    // -----------------------------------------------------------------------
    // Scenario 6 – Input validation (null / blank customerId, empty/null cart)
    // These are handled by OrderProcessor itself before any mock is consulted,
    // so no mock stubbing is needed here.
    // -----------------------------------------------------------------------

    @Test
    void process_nullCustomerId_throwsIllegalArgument() {
        cart.addItem(widget, 1);
        assertThatThrownBy(() -> orderProcessor.process(null, cart))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(inventoryService, paymentGateway);
    }

    @Test
    void process_blankCustomerId_throwsIllegalArgument() {
        cart.addItem(widget, 1);
        assertThatThrownBy(() -> orderProcessor.process("   ", cart))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(inventoryService, paymentGateway);
    }

    @Test
    void process_emptyCart_throwsIllegalArgument() {
        // cart has no items
        assertThatThrownBy(() -> orderProcessor.process("customer-1", cart))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(inventoryService, paymentGateway);
    }
}
