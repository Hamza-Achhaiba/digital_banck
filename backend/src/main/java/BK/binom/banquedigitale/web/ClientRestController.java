package BK.binom.banquedigitale.web;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import BK.binom.banquedigitale.dtos.ClientDTO;
import BK.binom.banquedigitale.exceptions.ClientNotFoundException;
import BK.binom.banquedigitale.security.CustomAuthenticationDetails;
import BK.binom.banquedigitale.service.BankService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import BK.binom.banquedigitale.entity.AdminAudit;
import BK.binom.banquedigitale.repository.AdminAuditRepository;

import java.util.Date;
import java.util.List;
import java.util.Map;

@RestController
@AllArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
@RequestMapping("/api")
public class ClientRestController {

    private final BankService bankService;
    private final AdminAuditRepository auditRepository;

    @GetMapping("/clients")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ClientDTO> clients() {
        return bankService.listClients();
    }

    @GetMapping("/clients/search")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ClientDTO> searchClients(@RequestParam(name = "keyword", defaultValue = "") String keyword) {
        return bankService.searchClients("%" + keyword + "%");
    }

    @GetMapping("/clients/{id}")
    public ClientDTO getClient(@PathVariable("id") Long clientId, Authentication auth) throws ClientNotFoundException {
        // Si l'utilisateur a le rôle CLIENT, s'assurer qu'il accède uniquement à ses propres données
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT"))) {
            CustomAuthenticationDetails details = (CustomAuthenticationDetails) auth.getDetails();
            Long authenticatedClientId = details.getClientId();

            if (authenticatedClientId == null || !clientId.equals(authenticatedClientId)) {
                throw new RuntimeException("Accès non autorisé");
            }
        }
        return bankService.getClient(clientId);
    }

    @PostMapping("/clients")
    @PreAuthorize("hasRole('ADMIN')")
    public ClientDTO saveClient(@RequestBody ClientDTO clientDTO) {
        return bankService.saveClient(clientDTO);
    }

    @PutMapping("/clients/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ClientDTO updateClient(@PathVariable("id") Long clientId, @RequestBody ClientDTO clientDTO) {
        clientDTO.setId(clientId);
        return bankService.updateClient(clientDTO);
    }

    @DeleteMapping("/clients/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteClient(@PathVariable("id") Long id, Authentication auth) {
        try {
            bankService.deleteClient(id);

            AdminAudit a = new AdminAudit();
            a.setUsername(auth != null ? auth.getName() : "SYSTEM");
            a.setAction("Suppression client id=" + id);
            a.setActionDate(new Date());
            auditRepository.save(a);

            return ResponseEntity.ok(Map.of("message", "Client supprimé"));
        } catch (ClientNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Client introuvable"));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Erreur lors de la suppression"));
        }
    }

    @PutMapping("/clients/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> activateClient(@PathVariable("id") Long id, Authentication auth) {
        try {
            bankService.activateClient(id);
            AdminAudit a = new AdminAudit();
            a.setUsername(auth != null ? auth.getName() : "SYSTEM");
            a.setAction("Activation client id=" + id);
            a.setActionDate(new Date());
            auditRepository.save(a);
            return ResponseEntity.ok(Map.of("message", "Client activé"));
        } catch (ClientNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Client introuvable"));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Erreur lors de l'activation"));
        }
    }

    @PutMapping("/clients/{id}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> suspendClient(@PathVariable("id") Long id, Authentication auth) {
        try {
            bankService.suspendClient(id);
            AdminAudit a = new AdminAudit();
            a.setUsername(auth != null ? auth.getName() : "SYSTEM");
            a.setAction("Suspension client id=" + id);
            a.setActionDate(new Date());
            auditRepository.save(a);
            return ResponseEntity.ok(Map.of("message", "Client suspendu"));
        } catch (ClientNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Client introuvable"));
        } catch (Exception ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "Erreur lors de la suspension"));
        }
    }
}