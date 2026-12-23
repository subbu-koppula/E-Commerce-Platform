package store;

import org.springframework.data.jpa.repository.*;
import java.util.*;
import jakarta.persistence.LockModeType;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByActiveTrueOrderByProductId();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Product> findByProductId(Long productId);
}
