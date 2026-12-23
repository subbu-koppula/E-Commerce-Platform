package store;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public record DemoData(JdbcTemplate db, PasswordEncoder encoder) implements CommandLineRunner {
    public void run(String... args) {
        // Only initialize the order counter in a brand new store.
        int rows = db.queryForObject("""
            SELECT (SELECT COUNT(*) FROM users) + (SELECT COUNT(*) FROM products)
                 + (SELECT COUNT(*) FROM store_orders)
            """, Integer.class);
        if (rows != 0) return;

        db.execute("ALTER TABLE store_orders AUTO_INCREMENT = 1042");
        account("Asha Rao", "customer@demo.test", "Customer123", "CUSTOMER");
        account("Dev Patel", "admin@demo.test", "Admin123", "ADMIN");
        db.update("""
            INSERT INTO products
            (product_id,title,description,category,image_key,price,stock_qty,active) VALUES
            (12,'Wireless Mouse','Compact wireless mouse','Input','mouse',800,3,true),
            (34,'Keyboard','Full-size wired keyboard','Input','keyboard',2500,5,true),
            (35,'USB Hub','Four USB ports','Connectivity','hub',650,8,true),
            (36,'Headphones','Padded ear cups','Audio','headphones',1200,6,true),
            (37,'Flash Drive','32 GB USB drive','Storage','drive',450,10,true),
            (38,'Webcam','HD video camera','Video','webcam',1500,4,true)
            """);
    }

    private void account(String name, String email, String password, String role) {
        db.update("INSERT INTO users (name,email,password_hash,role,enabled) VALUES (?,?,?,?,true)",
                name, email, encoder.encode(password), role);
    }
}
