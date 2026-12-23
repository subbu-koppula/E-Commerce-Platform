package store;

import jakarta.persistence.*;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long userId;
    public String name;
    @Column(unique = true, nullable = false)
    public String email;
    @com.fasterxml.jackson.annotation.JsonIgnore
    public String passwordHash;
    public String role = "CUSTOMER";
    public boolean enabled = true;
}
