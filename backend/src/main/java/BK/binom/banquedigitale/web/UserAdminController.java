package BK.binom.banquedigitale.web;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import BK.binom.banquedigitale.entity.AccountStatus;
import BK.binom.banquedigitale.entity.AdminAudit;
import BK.binom.banquedigitale.repository.AdminAuditRepository;
import BK.binom.banquedigitale.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.Map;

@RestController
@AllArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
@RequestMapping("/api")
public class UserAdminController {

    private final UserRepository userRepository;
    private final AdminAuditRepository auditRepository;

    @PutMapping("/users/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> activateUser(@PathVariable("id") Long id, Authentication auth) {
        return userRepository.findById(id).map(u -> {
            u.setStatus(AccountStatus.ACTIVE);
            userRepository.save(u);
            AdminAudit a = new AdminAudit();
            a.setUsername(auth != null ? auth.getName() : "SYSTEM");
            a.setAction("Activation user id=" + id);
            a.setActionDate(new Date());
            auditRepository.save(a);
            return ResponseEntity.ok(Map.of("message", "User activé"));
        }).orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User introuvable")));
    }

    @PutMapping("/users/{id}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> suspendUser(@PathVariable("id") Long id, Authentication auth) {
        return userRepository.findById(id).map(u -> {
            u.setStatus(AccountStatus.SUSPENDED);
            userRepository.save(u);
            AdminAudit a = new AdminAudit();
            a.setUsername(auth != null ? auth.getName() : "SYSTEM");
            a.setAction("Suspension user id=" + id);
            a.setActionDate(new Date());
            auditRepository.save(a);
            return ResponseEntity.ok(Map.of("message", "User suspendu"));
        }).orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "User introuvable")));
    }
}
