package store;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
public class OrderService {
    private final ProductRepository products;
    private final OrderRepository orders;
    private final UserRepository users;

    public OrderService(ProductRepository products, OrderRepository orders, UserRepository users) {
        this.products = products;
        this.orders = orders;
        this.users = users;
    }

    public record Line(Long productId, Integer quantity) {}
    public record Cart(List<Line> items) {}
    public record Receipt(Long orderId, BigDecimal totalAmount, String status) {}
    public static class PaymentDeclined extends RuntimeException {}

    @Transactional
    public Receipt checkout(String email, Cart cart, boolean simulateFailure) {
        if (cart.items == null || cart.items.isEmpty())
            throw new ResponseStatusException(BAD_REQUEST, "Your cart is empty.");

        // Combine duplicates and always acquire locks in the same order.
        Map<Long, Long> quantities = new TreeMap<>();
        for (Line line : cart.items) {
            if (line == null || line.productId == null || line.quantity == null || line.quantity < 1)
                throw new ResponseStatusException(BAD_REQUEST, "Each product needs a positive whole quantity.");
            quantities.merge(line.productId, line.quantity.longValue(), Long::sum);
        }

        Order order = new Order();
        order.user = users.findByEmail(email).orElseThrow();
        for (var entry : quantities.entrySet()) {
            Product product = products.findByProductId(entry.getKey()).filter(p -> p.active)
                    .orElseThrow(() -> new ResponseStatusException(CONFLICT, "Product unavailable. Remove it from your cart."));
            long quantity = entry.getValue();
            if (quantity > product.stockQty)
                throw new ResponseStatusException(CONFLICT, product.title + " has only " + product.stockQty + " available.");

            OrderItem item = new OrderItem();
            item.order = order;
            item.product = product;
            item.quantity = (int) quantity;
            item.unitPrice = product.price;
            order.items.add(item);
            order.totalAmount = order.totalAmount.add(item.unitPrice.multiply(BigDecimal.valueOf(quantity)));
        }
        if (order.totalAmount.precision() > 12)
            throw new ResponseStatusException(BAD_REQUEST, "Order total is too large.");

        orders.saveAndFlush(order);
        if (simulateFailure) throw new PaymentDeclined();

        // Hibernate commits changes to these managed entities together.
        order.status = "CONFIRMED";
        for (OrderItem item : order.items) item.product.stockQty -= item.quantity;
        return new Receipt(order.orderId, order.totalAmount, order.status);
    }
}
