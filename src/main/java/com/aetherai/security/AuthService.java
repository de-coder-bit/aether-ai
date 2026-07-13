package com.aetherai.security;

import com.aetherai.user.Role;
import com.aetherai.user.User;
import com.aetherai.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder encoder,
                       AuthenticationManager authManager, JwtService jwtService) {
        this.users = users;
        this.encoder = encoder;
        this.authManager = authManager;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest req) {
        if (users.existsByUsername(req.username())) {
            throw new IllegalArgumentException("Username already taken: " + req.username());
        }
        User user = users.save(new User(req.username(), encoder.encode(req.password()), Set.of(Role.ROLE_USER)));
        log.info("Registered user '{}'", user.getUsername());
        return new AuthResponse(jwtService.generateToken(user), user.getUsername(),
                user.getRoles(), jwtService.expirationMs());
    }

    public AuthResponse login(LoginRequest req) {
        // Delegates credential verification to the DaoAuthenticationProvider (BCrypt match).
        authManager.authenticate(new UsernamePasswordAuthenticationToken(req.username(), req.password()));
        User user = users.findByUsername(req.username())
                .orElseThrow(() -> new UsernameNotFoundException(req.username()));
        return new AuthResponse(jwtService.generateToken(user), user.getUsername(),
                user.getRoles(), jwtService.expirationMs());
    }
}
