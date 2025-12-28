package BK.binom.banquedigitale.web;

import BK.binom.banquedigitale.dtos.LoginRequest;
import BK.binom.banquedigitale.dtos.LoginResponse;
import BK.binom.banquedigitale.entity.User;
import BK.binom.banquedigitale.repository.UserRepository;
import BK.binom.banquedigitale.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin("*")
public class AuthController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new RuntimeException("Identifiants invalides"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Identifiants invalides");
        }

        if (user.getStatus() != null && user.getStatus().toString().equals("SUSPENDED")) {
            return ResponseEntity.status(org.springframework.http.HttpStatus.FORBIDDEN).body(java.util.Map.of("error", "Compte suspendu"));
        }

        Long clientId = user.getClient() != null ? user.getClient().getId() : null;

        String token = jwtUtil.generateToken(
                user.getEmail(),
                new ArrayList<>(user.getRoles()),
                clientId
        );

        return ResponseEntity.ok(new LoginResponse(
                token,
                user.getEmail(),
                user.getNom(),
                new ArrayList<>(user.getRoles()),
                clientId
        ));
    }
}