package BK.binom.banquedigitale.service;

import BK.binom.banquedigitale.dtos.*;
import BK.binom.banquedigitale.entity.*;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import BK.binom.banquedigitale.dtos.*;
import BK.binom.banquedigitale.entity.*;
import BK.binom.banquedigitale.exceptions.ClientNotFoundException;
import BK.binom.banquedigitale.exceptions.CompteBancaireNotFoundException;
import BK.binom.banquedigitale.exceptions.SoldeNotSufficentException;
import BK.binom.banquedigitale.repository.ClientRepository;
import BK.binom.banquedigitale.repository.CompteRepository;
import BK.binom.banquedigitale.repository.OperationRepository;
import BK.binom.banquedigitale.repository.UserRepository;
import BK.binom.banquedigitale.dtos.*;
import BK.binom.banquedigitale.entity.*;
import BK.binom.banquedigitale.exceptions.*;
import BK.binom.banquedigitale.mappers.BankAccountMapperImpl;
import BK.binom.banquedigitale.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashMap;
import java.util.Map;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
@AllArgsConstructor
@Slf4j
public class BankServiceImpl implements BankService {

    private final ClientRepository clientRepository;
    private final CompteRepository compteBancaireRepository;
    private final OperationRepository operationRepository;
    private final BankAccountMapperImpl dtoMapper;
    private final UserRepository userRepository;

    // ----- Gestion des clients -----
    @Override
    public ClientDTO saveClient(ClientDTO clientDTO) {
        log.info("Enregistrement d'un client");
        Client client = dtoMapper.fromClientDTO(clientDTO);
        if (client.getCreatedAt() == null) {
            client.setCreatedAt(new Date());
        }
        Client savedClient = clientRepository.save(client);
        return dtoMapper.fromClient(savedClient);
    }

    @Override
    public List<ClientDTO> listClients() {
        List<Client> clients = clientRepository.findAll();
        return clients.stream().map(c -> {
            ClientDTO dto = dtoMapper.fromClient(c);
            dto.setStatus(computeClientStatus(c));
            return dto;
        }).collect(Collectors.toList());
    }

    @Override
    public ClientDTO getClient(Long clientId) throws ClientNotFoundException {
        Client client = clientRepository.findById(clientId)
            .orElseThrow(() -> new ClientNotFoundException("Client introuvable"));
        ClientDTO dto = dtoMapper.fromClient(client);
        dto.setStatus(computeClientStatus(client));
        return dto;
    }

    @Override
    public ClientDTO updateClient(ClientDTO clientDTO) {
        Client client = dtoMapper.fromClientDTO(clientDTO);
        Client savedClient = clientRepository.save(client);
        ClientDTO dto = dtoMapper.fromClient(savedClient);
        dto.setStatus(computeClientStatus(savedClient));
        return dto;
    }

    @Override
    public void deleteClient(Long clientId) throws ClientNotFoundException {
        Client client = clientRepository.findById(clientId)
            .orElseThrow(() -> new ClientNotFoundException("Client introuvable"));

        // Supprimer les opérations liées à chaque compte du client
        List<CompteBancaire> comptes = compteBancaireRepository.findByClient(client);
        if (comptes != null && !comptes.isEmpty()) {
            for (CompteBancaire compte : comptes) {
                List<Operation> ops = operationRepository.findByCompte(compte);
                if (ops != null && !ops.isEmpty()) {
                    operationRepository.deleteAll(ops);
                }
            }
            // Supprimer les comptes après avoir supprimé leurs opérations
            compteBancaireRepository.deleteAll(comptes);
        }

        // Supprimer enfin le client
        clientRepository.delete(client);
    }

    @Override
    public void activateClient(Long clientId) throws ClientNotFoundException {
        Client client = clientRepository.findById(clientId)
            .orElseThrow(() -> new ClientNotFoundException("Client introuvable"));
        client.setStatus(AccountStatus.ACTIVE);
        clientRepository.save(client);
        userRepository.findByClientId(clientId).ifPresent(u -> {
            u.setStatus(AccountStatus.ACTIVE);
            userRepository.save(u);
        });
    }

    @Override
    public void suspendClient(Long clientId) throws ClientNotFoundException {
        Client client = clientRepository.findById(clientId)
            .orElseThrow(() -> new ClientNotFoundException("Client introuvable"));
        // Mark client as suspended and cascade to all their accounts within the same transaction
        client.setStatus(AccountStatus.SUSPENDED);
        clientRepository.save(client);

        // Suspend associated user account if any
        userRepository.findByClientId(clientId).ifPresent(u -> {
            u.setStatus(AccountStatus.SUSPENDED);
            userRepository.save(u);
        });

        // Retrieve all accounts for this client and set to SUSPENDED if not already
        List<CompteBancaire> comptes = compteBancaireRepository.findByClient(client);
        if (comptes != null && !comptes.isEmpty()) {
            boolean modified = false;
            for (CompteBancaire compte : comptes) {
                if (compte.getStatus() != AccountStatus.SUSPENDED) {
                    compte.setStatus(AccountStatus.SUSPENDED);
                    modified = true;
                }
            }
            if (modified) {
                compteBancaireRepository.saveAll(comptes);
            }
        }
    }

    @Override
    public List<ClientDTO> searchClients(String keyword) {
        List<Client> clients = clientRepository.searchClient(keyword);
        return clients.stream().map(c -> {
            ClientDTO dto = dtoMapper.fromClient(c);
            dto.setStatus(computeClientStatus(c));
            return dto;
        }).collect(Collectors.toList());
    }

    /**
     * Compute client status based on stored client flag and associated accounts
     * - CREATED: client has no accounts
     * - ACTIVATED: has at least one ACTIVE account
     * - SUSPENDED: explicitly suspended OR all accounts suspended
     */
    private BK.binom.banquedigitale.entity.ClientStatus computeClientStatus(Client client) {
        // Explicitly suspended client
        if (client.getStatus() == AccountStatus.SUSPENDED) return BK.binom.banquedigitale.entity.ClientStatus.SUSPENDED;

        List<CompteBancaire> comptes = compteBancaireRepository.findByClient(client);
        if (comptes == null || comptes.isEmpty()) return BK.binom.banquedigitale.entity.ClientStatus.CREATED;

        boolean anyActive = comptes.stream().anyMatch(c -> c.getStatus() == AccountStatus.ACTIVE);
        boolean allSuspended = comptes.stream().allMatch(c -> c.getStatus() == AccountStatus.SUSPENDED);

        if (allSuspended) return BK.binom.banquedigitale.entity.ClientStatus.SUSPENDED;
        if (anyActive) return BK.binom.banquedigitale.entity.ClientStatus.ACTIVATED;
        return BK.binom.banquedigitale.entity.ClientStatus.CREATED;
    }

    // ----- Gestion des comptes -----
    @Override
    public CompteCourantDTO saveCompteCourantBancaire(double initialBalance, double decouvert, Long clientId)
            throws ClientNotFoundException {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new ClientNotFoundException("Client introuvable"));
        CompteCourant compte = new CompteCourant();
        compte.setId(UUID.randomUUID().toString());
        compte.setDateCreation(new Date());
        compte.setSolde(initialBalance);
        compte.setDecouvert(decouvert);
        compte.setClient(client);
        CompteCourant saved = compteBancaireRepository.save(compte);
        return dtoMapper.fromCompteCourant(saved);
    }

    @Override
    public CompteEpargneDTO saveCompteEpargneBancaire(double initialBalance, double tauxInteret, Long clientId)
            throws ClientNotFoundException {
        Client client = clientRepository.findById(clientId)
            .orElseThrow(() -> new ClientNotFoundException("Client introuvable"));
        CompteEpargne compte = new CompteEpargne();
        compte.setId(UUID.randomUUID().toString());
        compte.setDateCreation(new Date());
        compte.setSolde(initialBalance);
        compte.setTauxInteret(tauxInteret);
        compte.setClient(client);
        CompteEpargne saved = compteBancaireRepository.save(compte);
        return dtoMapper.fromCompteEpargne(saved);
    }

    @Override
    public CompteBancaireDTO getCompteBancaire(String compteId) throws CompteBancaireNotFoundException {
        CompteBancaire compte = compteBancaireRepository.findById(compteId)
                .orElseThrow(() -> new CompteBancaireNotFoundException("Compte introuvable"));
        if (compte instanceof CompteCourant)
            return dtoMapper.fromCompteCourant((CompteCourant) compte);
        else
            return dtoMapper.fromCompteEpargne((CompteEpargne) compte);
    }

    @Override
    public List<CompteBancaireDTO> listCompteBancaire() {
        List<CompteBancaire> comptes = compteBancaireRepository.findAll();
        return comptes.stream().map(c -> {
            if (c instanceof CompteCourant) return dtoMapper.fromCompteCourant((CompteCourant) c);
            else return dtoMapper.fromCompteEpargne((CompteEpargne) c);
        }).collect(Collectors.toList());
    }

    // ----- Opérations -----
    @Override
    public void debit(String compteId, double montant, String description)
            throws CompteBancaireNotFoundException, SoldeNotSufficentException {
        CompteBancaire compte = compteBancaireRepository.findById(compteId)
                .orElseThrow(() -> new CompteBancaireNotFoundException("Compte introuvable"));
        if (compte.getStatus() == AccountStatus.SUSPENDED) {
            throw new BK.binom.banquedigitale.exceptions.AccountSuspendedException("Le compte émetteur est suspendu. Opération impossible.");
        }
        if (compte.getSolde() < montant)
            throw new SoldeNotSufficentException("Solde insuffisant");
        Operation op = new Operation();
        op.setType(TypeOp.DEBIT);
        op.setMontant(montant);
        op.setDescription(description);
        op.setDateOp(new Date());
        op.setCompte(compte);
        operationRepository.save(op);
        compte.setSolde(compte.getSolde() - montant);
        compteBancaireRepository.save(compte);
    }

    @Override
    public void credit(String compteId, double montant, String description)
            throws CompteBancaireNotFoundException {
        CompteBancaire compte = compteBancaireRepository.findById(compteId)
            .orElseThrow(() -> new CompteBancaireNotFoundException("Compte introuvable"));
        if (compte.getStatus() == AccountStatus.SUSPENDED) {
            throw new BK.binom.banquedigitale.exceptions.AccountSuspendedException("Le compte destinataire est suspendu. Opération impossible.");
        }
        Operation op = new Operation();
        op.setType(TypeOp.CREDIT);
        op.setMontant(montant);
        op.setDescription(description);
        op.setDateOp(new Date());
        op.setCompte(compte);
        operationRepository.save(op);
        compte.setSolde(compte.getSolde() + montant);
        compteBancaireRepository.save(compte);
    }

    @Override
    public void virement(String compteIdSource, String compteIdDestination, double montant)
            throws CompteBancaireNotFoundException, SoldeNotSufficentException {
        // debit will check source status and balance
        debit(compteIdSource, montant, "Virement vers " + compteIdDestination);
        credit(compteIdDestination, montant, "Virement depuis " + compteIdSource);
    }

    @Override
    public void activateAccount(String accountId) throws CompteBancaireNotFoundException {
        CompteBancaire compte = compteBancaireRepository.findById(accountId)
                .orElseThrow(() -> new CompteBancaireNotFoundException("Compte introuvable"));
        compte.setStatus(AccountStatus.ACTIVE);
        compteBancaireRepository.save(compte);
    }

    @Override
    public void suspendAccount(String accountId) throws CompteBancaireNotFoundException {
        CompteBancaire compte = compteBancaireRepository.findById(accountId)
                .orElseThrow(() -> new CompteBancaireNotFoundException("Compte introuvable"));
        compte.setStatus(AccountStatus.SUSPENDED);
        compteBancaireRepository.save(compte);
    }

    @Override
    public List<AccountOperationDTO> accountHistory(String compteId) throws CompteBancaireNotFoundException {
        CompteBancaire compte = compteBancaireRepository.findById(compteId)
            .orElseThrow(() -> new CompteBancaireNotFoundException("Compte introuvable"));
        List<Operation> ops = operationRepository.findByCompte(compte); // utilise le compte, pas l'ID Long
        return ops.stream().map(dtoMapper::fromOperation).collect(Collectors.toList());
    }

    @Override
    public AccountHistoryDTO getAccountHistory(String compteId, int page, int size)
            throws CompteBancaireNotFoundException {
        CompteBancaire compte = compteBancaireRepository.findById(compteId)
                .orElseThrow(() -> new CompteBancaireNotFoundException("Compte introuvable"));
        Page<Operation> operations = operationRepository
                .findByCompteOrderByDateOpDesc(compte, PageRequest.of(page, size));

        AccountHistoryDTO history = new AccountHistoryDTO();
        List<AccountOperationDTO> opsDTO = operations.getContent().stream()
                .map(dtoMapper::fromOperation)
                .collect(Collectors.toList());

        history.setAccountOperationDTOS(opsDTO);
        history.setAccountId(compte.getId());
        history.setBalance(compte.getSolde());
        history.setStatus(compte.getStatus());
        history.setCurrentPage(page);
        history.setPageSize(size);
        history.setTotalPages(operations.getTotalPages());

        return history;
    }
    @Override
    public List<CompteBancaireDTO> getAccountsByClient(Long clientId)
            throws ClientNotFoundException {

        Client client = clientRepository.findById(clientId)
            .orElseThrow(() -> new ClientNotFoundException("Client introuvable"));

        List<CompteBancaire> comptes = compteBancaireRepository.findByClient(client);

        return comptes.stream().map(c -> {
            if (c instanceof CompteCourant)
                return dtoMapper.fromCompteCourant((CompteCourant) c);
            else
                return dtoMapper.fromCompteEpargne((CompteEpargne) c);
        }).collect(Collectors.toList());
    }
    @Override
    public DashboardDTO getDashboardStats() {
        return getDashboardStats(null);
    }

    @Override
    public DashboardDTO getDashboardStats(String period) {
        DashboardDTO stats = new DashboardDTO();

        java.util.Date start = null;
        java.util.Date end = new java.util.Date();

        if (period != null) {
            String p = period.trim().toUpperCase();
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            java.time.ZoneId zone = java.time.ZoneId.systemDefault();
            java.time.LocalDate startLd;
            switch (p) {
                case "TODAY":
                    start = java.util.Date.from(now.toLocalDate().atStartOfDay(zone).toInstant());
                    break;
                case "WEEK":
                    startLd = now.toLocalDate().with(java.time.DayOfWeek.MONDAY);
                    start = java.util.Date.from(startLd.atStartOfDay(zone).toInstant());
                    break;
                case "MONTH":
                    startLd = now.toLocalDate().withDayOfMonth(1);
                    start = java.util.Date.from(startLd.atStartOfDay(zone).toInstant());
                    break;
                case "YEAR":
                    startLd = now.toLocalDate().withDayOfYear(1);
                    start = java.util.Date.from(startLd.atStartOfDay(zone).toInstant());
                    break;
                default:
                    start = null;
            }
        }

        // Total clients (créés dans la période si fournie, sinon tous)
        if (start != null) {
            stats.setTotalClients((int) clientRepository.countByCreatedAtBetween(start, end));
        } else {
            stats.setTotalClients((int) clientRepository.count());
        }

        // Comptes dans la période
        List<CompteBancaire> comptes;
        if (start != null) {
            comptes = compteBancaireRepository.findByDateCreationBetween(start, end);
        } else {
            comptes = compteBancaireRepository.findAll();
        }

        stats.setTotalComptes(comptes.size());

        long comptesEpargne = comptes.stream().filter(c -> c instanceof CompteEpargne).count();
        stats.setComptesEpargne((int) comptesEpargne);
        stats.setComptesCourant(comptes.size() - (int) comptesEpargne);

        double soldeTotal = comptes.stream().mapToDouble(CompteBancaire::getSolde).sum();
        stats.setSoldeTotal(soldeTotal);

        // Solde par client (pour les comptes inclus dans la période)
        Map<String, Double> soldeParClient = new HashMap<>();
        Map<String, Double> sums = new HashMap<>();
        for (CompteBancaire c : comptes) {
            String name = c.getClient() != null ? c.getClient().getNom() : "Inconnu";
            sums.put(name, sums.getOrDefault(name, 0.0) + c.getSolde());
        }
        stats.setSoldeParClient(sums);

        return stats;
    }
}
