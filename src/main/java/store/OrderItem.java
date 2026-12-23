package store;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long itemId;
    @ManyToOne(optional = false)
    Order order;
    @ManyToOne(optional = false)
    Product product;
    int quantity;
    @Column(precision = 12, scale = 2)
    BigDecimal unitPrice;
}
