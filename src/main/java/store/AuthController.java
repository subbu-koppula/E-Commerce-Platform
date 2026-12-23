package store;

import java.time.Instant;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/auth")
public record AuthController(UserRepository users, PasswordEncoder encoder, JwtEncoder tokens) {
    record Credentials(String name, String email, String password) {
        String address() {
            return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        }
    }
    record Login(String token, String role, String name) {}

    @PostMapping("/register")
    @ResponseStatus(CREATED)
    void register(@RequestBody Credentials input) {
        if (input.name == null || input.name.isBlank() || input.name.length() > 100 ||
            !input.address().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || input.address().length() > 255 ||
            input.password == null || input.password.isBlank() ||
            input.password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(BAD_REQUEST, "Enter a name, valid email and password (max 72 bytes).");
        }
        if (users.findByEmail(input.address()).isPresent())
            throw new ResponseStatusException(CONFLICT, "Email already registered.");
        User user = new User();
        user.name = input.name.strip();
        user.email = input.address();
        user.passwordHash = encoder.encode(input.password);
        users.save(user);
    }

    @PostMapping("/login")
    Login login(@RequestBody Credentials input) {
        User user = users.findByEmail(input.address()).orElse(null);
        if (user == null || !user.enabled || input.password == null ||
                !encoder.matches(input.password, user.passwordHash)) {
            throw new ResponseStatusException(UNAUTHORIZED, "Invalid credentials or disabled account.");
        }
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().subject(user.email)
                .issuedAt(now).expiresAt(now.plusSeconds(7200)).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = tokens.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Login(token, user.role, user.name);
    }
}
