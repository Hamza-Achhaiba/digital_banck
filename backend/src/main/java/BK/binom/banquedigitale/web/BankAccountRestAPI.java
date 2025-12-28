package BK.binom.banquedigitale.web;

import BK.binom.banquedigitale.dtos.*;
import BK.binom.banquedigitale.dtos.*;
import BK.binom.banquedigitale.entity.AdminAudit;
import BK.binom.banquedigitale.repository.AdminAuditRepository;
import BK.binom.banquedigitale.dtos.*;
import BK.binom.banquedigitale.exceptions.ClientNotFoundException;
import BK.binom.banquedigitale.exceptions.CompteBancaireNotFoundException;
import BK.binom.banquedigitale.exceptions.SoldeNotSufficentException;
import BK.binom.banquedigitale.security.CustomAuthenticationDetails;
import BK.binom.banquedigitale.service.BankService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@CrossOrigin("*")
@RequestMapping("/api")
public class BankAccountRestAPI {

    private final BankService bankService;
    private final AdminAuditRepository auditRepository;

    public BankAccountRestAPI(BankService bankService, AdminAuditRepository auditRepository) {
        this.bankService = bankService;
        this.auditRepository = auditRepository;
    }

    private Long getAuthenticatedClientId(Authentication auth) {
        if (auth.getDetails() instanceof CustomAuthenticationDetails) {
            return ((CustomAuthenticationDetails) auth.getDetails()).getClientId();
        }
        return null;
    }

    // ===================== COMPTES =====================

    @GetMapping("/accounts/{accountId}")
    public CompteBancaireDTO getBankAccount(@PathVariable String accountId, Authentication auth)
            throws CompteBancaireNotFoundException {
        CompteBancaireDTO compte = bankService.getCompteBancaire(accountId);

        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT"))) {
            Long authenticatedClientId = getAuthenticatedClientId(auth);
            if (compte.getClientdto() == null || !compte.getClientdto().getId().equals(authenticatedClientId)) {
                throw new RuntimeException("Accès non autorisé à ce compte");
            }
        }

        return compte;
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasRole('ADMIN')")
    public List<CompteBancaireDTO> listAccounts() {
        return bankService.listCompteBancaire();
    }

    @GetMapping("/accounts/{accountId}/operations")
    public List<AccountOperationDTO> getHistory(@PathVariable String accountId, Authentication auth)
            throws CompteBancaireNotFoundException {
        CompteBancaireDTO compte = bankService.getCompteBancaire(accountId);

        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT"))) {
            Long authenticatedClientId = getAuthenticatedClientId(auth);
            if (compte.getClientdto() == null || !compte.getClientdto().getId().equals(authenticatedClientId)) {
                throw new RuntimeException("Accès non autorisé");
            }
        }

        return bankService.accountHistory(accountId);
    }

    @GetMapping("/accounts/{accountId}/pageOperations")
    public AccountHistoryDTO getAccountHistory(
            @PathVariable String accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            Authentication auth
    ) throws CompteBancaireNotFoundException {
        CompteBancaireDTO compte = bankService.getCompteBancaire(accountId);

        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT"))) {
            Long authenticatedClientId = getAuthenticatedClientId(auth);
            if (compte.getClientdto() == null || !compte.getClientdto().getId().equals(authenticatedClientId)) {
                throw new RuntimeException("Accès non autorisé");
            }
        }

        return bankService.getAccountHistory(accountId, page, size);
    }

    // ===================== OPÉRATIONS =====================

    @PostMapping("/accounts/debit")
    public DebitDTO debit(@RequestBody DebitDTO dto, Authentication auth)
            throws CompteBancaireNotFoundException, SoldeNotSufficentException {

        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT"))) {
            CompteBancaireDTO compte = bankService.getCompteBancaire(dto.getId());
            Long authenticatedClientId = getAuthenticatedClientId(auth);
            if (compte.getClientdto() == null || !compte.getClientdto().getId().equals(authenticatedClientId)) {
                throw new RuntimeException("Vous ne pouvez débiter que vos propres comptes");
            }
        }

        bankService.debit(dto.getId(), dto.getAmount(), dto.getDescription());
        return dto;
    }

    @PostMapping("/accounts/credit")
    public CreditDTO credit(@RequestBody CreditDTO dto, Authentication auth)
            throws CompteBancaireNotFoundException {

        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT"))) {
            CompteBancaireDTO compte = bankService.getCompteBancaire(dto.getAccountId());
            Long authenticatedClientId = getAuthenticatedClientId(auth);
            if (compte.getClientdto() == null || !compte.getClientdto().getId().equals(authenticatedClientId)) {
                throw new RuntimeException("Vous ne pouvez créditer que vos propres comptes");
            }
        }

        bankService.credit(dto.getAccountId(), dto.getAmount(), dto.getDescription());
        return dto;
    }

    @PostMapping("/accounts/transfer")
    public void transfer(@RequestBody TransferRequestDTO dto, Authentication auth)
            throws CompteBancaireNotFoundException, SoldeNotSufficentException {

        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT"))) {
            CompteBancaireDTO compteSource = bankService.getCompteBancaire(dto.getAccountSource());
            Long authenticatedClientId = getAuthenticatedClientId(auth);
            if (compteSource.getClientdto() == null || !compteSource.getClientdto().getId().equals(authenticatedClientId)) {
                throw new RuntimeException("Vous ne pouvez faire des virements qu'à partir de vos propres comptes");
            }
        }

        bankService.virement(dto.getAccountSource(), dto.getAccountDestination(), dto.getAmount());
    }

    // ===================== ADMIN: ACTIVER / SUSPENDRE COMPTE =====================

    @PutMapping("/accounts/{accountId}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public void activateAccount(@PathVariable String accountId) throws CompteBancaireNotFoundException {
        bankService.activateAccount(accountId);
        // audit could be added if needed
    }

    @PutMapping("/accounts/{accountId}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    public void suspendAccount(@PathVariable String accountId) throws CompteBancaireNotFoundException {
        bankService.suspendAccount(accountId);
    }

    // ===================== CLIENT → COMPTES =====================

    @GetMapping("/clients/{clientId}/accounts")
    public List<CompteBancaireDTO> getAccountsByClient(@PathVariable Long clientId, Authentication auth)
            throws ClientNotFoundException {

        System.out.println("---- Request: GET /clients/" + clientId + "/accounts ----");
        System.out.println("User email: " + auth.getName());
        System.out.println("Authorities: " + auth.getAuthorities());
        System.out.println("Details class: " + (auth.getDetails() != null ? auth.getDetails().getClass().getName() : "null"));

        Long authenticatedClientId = getAuthenticatedClientId(auth);
        System.out.println("Authenticated clientId: " + authenticatedClientId + " - Requested: " + clientId);

        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT"))) {
            System.out.println("ROLE_CLIENT detected");
            if (authenticatedClientId == null) {
                System.err.println("ERREUR CRITIQUE : authenticatedClientId est NULL");
                throw new RuntimeException("Client ID manquant dans le token");
            }
            if (!clientId.equals(authenticatedClientId)) {
                System.err.println("ERREUR : Client ID ne correspond pas. Demandé: " + clientId + ", Authentifié: " + authenticatedClientId);
                throw new RuntimeException("Accès non autorisé");
            }
            System.out.println("Accès client autorisé");
        } else {
            System.out.println("Admin access granted");
        }

        System.out.println("---- End request ----");

        return bankService.getAccountsByClient(clientId);
    }

    @PostMapping("/clients/{clientId}/accounts")
    @PreAuthorize("hasRole('ADMIN')")
    public CompteBancaireDTO createAccount(@PathVariable Long clientId, @Valid @RequestBody CreateAccountRequest req) {

        if (req.getInitialBalance() == null || req.getInitialBalance() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "initialBalance must be non-negative");
        }

        String type = req.getType();
        if (type == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "type is required");
        }

        try {
            if ("COURANT".equalsIgnoreCase(type)) {
                double overdraft = req.getOverdraft() != null ? req.getOverdraft() : 0.0;
                CompteBancaireDTO created = bankService.saveCompteCourantBancaire(req.getInitialBalance(), overdraft, clientId);
                // audit
                AdminAudit a = new AdminAudit();
                a.setUsername("SYSTEM");
                a.setAction("Ajout compte COURANT id=" + created.getId() + " (client=" + clientId + ")");
                a.setActionDate(new java.util.Date());
                auditRepository.save(a);
                return created;
            } else if ("EPARGNE".equalsIgnoreCase(type)) {
                double taux = req.getInterestRate() != null ? req.getInterestRate() : 0.0;
                CompteBancaireDTO created = bankService.saveCompteEpargneBancaire(req.getInitialBalance(), taux, clientId);
                AdminAudit a = new AdminAudit();
                a.setUsername("SYSTEM");
                a.setAction("Ajout compte EPARGNE id=" + created.getId() + " (client=" + clientId + ")");
                a.setActionDate(new java.util.Date());
                auditRepository.save(a);
                return created;
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown account type: " + type);
            }
        } catch (ClientNotFoundException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        }
    }
}
