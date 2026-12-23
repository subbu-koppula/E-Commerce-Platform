package store;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "store_orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long orderId;
    @ManyToOne(optional = false)
    User user;
    @Column(precision = 12, scale = 2)
    BigDecimal totalAmount = BigDecimal.ZERO;
    String status = "PENDING";
    Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("itemId")
    List<OrderItem> items = new ArrayList<>();
}
