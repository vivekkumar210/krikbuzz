package com.Krikbuzz.demo.auth;

import com.Krikbuzz.demo.common.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public record Signup(
            @NotBlank @Email String email,
            @NotNull @Size(min = 6) String password,
            @NotBlank String name
    ) {}

    public record Login(
            @NotBlank String email,
            @NotBlank String password
    ) {}

    record User(long id, String email, String passwordHash, String name, String role) {}

    private final JdbcClient db;
    private final PasswordEncoder passwords;
    private final JwtEncoder encoder;

    public AuthController(JdbcClient db, PasswordEncoder passwords, JwtEncoder encoder) {
        this.db = db;
        this.passwords = passwords;
        this.encoder = encoder;
    }

    @PostMapping("/signup")
    public Map<String, Object> signup(@Valid @RequestBody Signup r) {
        try {
            db.sql("insert into users (email, password_hash, name) values (?, ?, ?)")
                    .params(r.email().toLowerCase(), passwords.encode(r.password()), r.name())
                    .update();
        } catch (DuplicateKeyException e) {
            throw new ApiException(409, "Email already registered");
        }
        return session(find(r.email()));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody Login r) {
        User u = find(r.email());
        if (u == null || !passwords.matches(r.password(), u.passwordHash())) {
            throw new ApiException(401, "Wrong email or password");
        }
        return session(u);
    }

    private User find(String email) {
        return db.sql("select * from users where email = ?")
                .param(email.toLowerCase())
                .query(User.class)
                .optional()
                .orElse(null);
    }

    private Map<String, Object> session(User u) {
        var claims = JwtClaimsSet.builder()
                .subject(String.valueOf(u.id()))
                .claim("role", u.role())
                .claim("name", u.name())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plus(Duration.ofDays(1)))
                .build();
        var params = JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                claims
        );
        return Map.of(
                "token", encoder.encode(params).getTokenValue(),
                "user", Map.of(
                        "id", u.id(),
                        "email", u.email(),
                        "name", u.name(),
                        "role", u.role()
                )
        );
    }
}