package store;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.Instant;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api")
public record OrderController(OrderService service, OrderRepository orders) {
    record Item(String title, int quantity, BigDecimal unitPrice) {}
    record History(Long orderId, Instant createdAt, String customer, List<Item> items,
                   BigDecimal totalAmount, String status) {}

    private History history(Order order) {
        var items = order.items.stream()
                .map(i -> new Item(i.product.title, i.quantity, i.unitPrice)).toList();
        return new History(order.orderId, order.createdAt, order.user.email, items,
                           order.totalAmount, order.status);
    }

    @PostMapping("/orders")
    @ResponseStatus(CREATED)
    OrderService.Receipt checkout(Principal buyer, @RequestBody OrderService.Cart cart,
                                  @RequestParam(defaultValue = "false") boolean simulateFailure) {
        return service.checkout(buyer.getName(), cart, simulateFailure);
    }

    @ExceptionHandler(OrderService.PaymentDeclined.class)
    @ResponseStatus(UNPROCESSABLE_ENTITY)
    Map<String, String> declined() {
        return Map.of("message", "Payment declined. No order was placed. Your cart is saved.");
    }

    @GetMapping("/orders")
    List<History> mine(Principal buyer) {
        return orders.findByUserEmailOrderByOrderIdDesc(buyer.getName()).stream().map(this::history).toList();
    }

    @GetMapping("/admin/orders")
    List<History> all() {
        return orders.findAllByOrderByOrderIdDesc().stream().map(this::history).toList();
    }

    @PatchMapping("/admin/orders/{id}/ship")
    void ship(@PathVariable Long id) {
        Order order = orders.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (!order.status.equals("CONFIRMED"))
            throw new ResponseStatusException(CONFLICT, "Only confirmed orders can ship.");
        order.status = "SHIPPED";
        orders.save(order);
    }
}
