package store;

import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = {"items.product", "user"})
    List<Order> findAllByOrderByOrderIdDesc();

    @EntityGraph(attributePaths = "items.product")
    List<Order> findByUserEmailOrderByOrderIdDesc(String email);
}
