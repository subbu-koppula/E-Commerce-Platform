package store;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long productId;
    @Version
    @Column(columnDefinition = "bigint default 0")
    public long version;
    public String title;
    public String description;
    public String category;
    public String imageKey;
    @Column(precision = 12, scale = 2)
    public BigDecimal price;
    public int stockQty;
    public boolean active = true;
}
