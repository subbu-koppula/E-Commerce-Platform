package store;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api")
public record AdminController(ProductRepository products, UserRepository users) {
    @ExceptionHandler(org.springframework.dao.OptimisticLockingFailureException.class)
    @ResponseStatus(CONFLICT)
    java.util.Map<String, String> changed() {
        return java.util.Map.of("message", "Product changed. Refresh and try again.");
    }

    @GetMapping("/products")
    List<Product> catalog() {
        return products.findByActiveTrueOrderByProductId();
    }

    record Details(String title, String category, String description, String imageKey,
                   BigDecimal price, Integer stockQty, Long version) {}

    private Product save(Product product, Details input) {
        if (input.title == null || input.title.isBlank() || input.title.length() > 100 ||
            input.category == null || input.category.isBlank() || input.category.length() > 60 ||
            (input.description != null && input.description.length() > 255) ||
            input.price == null || input.price.signum() <= 0 || input.price.scale() > 2 ||
            input.price.compareTo(new BigDecimal("9999999999.99")) > 0 ||
            input.stockQty == null || input.stockQty < 0)
            throw new ResponseStatusException(BAD_REQUEST, "Check title, category, positive price and stock.");

        product.title = input.title.strip();
        product.category = input.category.strip();
        product.description = input.description;
        product.imageKey = input.imageKey != null && input.imageKey.matches("mouse|keyboard|hub|headphones|drive|webcam")
                ? input.imageKey : "default";
        product.price = input.price;
        product.stockQty = input.stockQty;
        return products.save(product);
    }

    private Product product(Long id) {
        return products.findById(id).filter(p -> p.active)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Product not found."));
    }

    @PostMapping("/admin/products")
    @ResponseStatus(CREATED)
    Product add(@RequestBody Details input) {
        return save(new Product(), input);
    }

    @PutMapping("/admin/products/{id}")
    Product edit(@PathVariable Long id, @RequestBody Details input) {
        Product current = product(id);
        if (input.version != null && input.version != current.version)
            throw new ResponseStatusException(CONFLICT, "Product changed. Click Edit again to load the latest stock.");
        return save(current, input);
    }

    @DeleteMapping("/admin/products/{id}")
    void remove(@PathVariable Long id) {
        Product product = product(id);
        product.active = false;
        products.save(product);
    }

    @GetMapping("/admin/users")
    List<User> accounts() {
        return users.findAll();
    }

    record Access(boolean enabled) {}

    @PatchMapping("/admin/users/{id}")
    void changeAccess(@PathVariable Long id, @RequestBody Access access) {
        User user = users.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (!user.role.equals("CUSTOMER"))
            throw new ResponseStatusException(FORBIDDEN, "Administrator accounts are protected.");
        user.enabled = access.enabled;
        users.save(user);
    }
}
