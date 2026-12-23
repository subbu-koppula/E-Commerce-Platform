package store;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:mysql://${DB_HOST:localhost}:${DB_PORT:3306}/datavalley_test?sslMode=DISABLED&allowPublicKeyRetrieval=true")
class CheckoutTest {
    @Autowired OrderService service;
    @Autowired ProductRepository products;
    @Autowired OrderRepository orders;

    private Product product;
    private long before;

    @BeforeEach
    void setup() {
        product = new Product();
        product.title = "Test mouse";
        product.price = new BigDecimal("800.00");
        product.stockQty = 3;
        products.save(product);
        before = orders.count();
    }

    OrderService.Receipt buy(int quantity, boolean decline) {
        var line = new OrderService.Line(product.productId, quantity);
        return service.checkout("customer@demo.test", new OrderService.Cart(List.of(line, line)), decline);
    }

    int stock() {
        return products.findById(product.productId).orElseThrow().stockQty;
    }

    @Test
    void combinesLinesAndCommits() {
        var receipt = buy(1, false);
        assertEquals("CONFIRMED", receipt.status());
        assertEquals(new BigDecimal("1600.00"), receipt.totalAmount());
        assertEquals(1, stock());
        assertEquals(before + 1, orders.count());
    }

    @Test
    void duplicateLinesCannotExceedStock() {
        var error = assertThrows(ResponseStatusException.class, () -> buy(2, false));
        assertEquals(409, error.getStatusCode().value());
        assertEquals(3, stock());
        assertEquals(before, orders.count());
    }

    @Test
    void declineRollsBackPendingOrder() {
        assertThrows(OrderService.PaymentDeclined.class, () -> buy(1, true));
        assertEquals(3, stock());
        assertEquals(before, orders.count());
    }
}
