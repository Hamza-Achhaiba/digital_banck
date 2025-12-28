package BK.binom.banquedigitale.service;

import BK.binom.banquedigitale.dtos.*;
import BK.binom.banquedigitale.dtos.*;
import BK.binom.banquedigitale.dtos.*;
import BK.binom.banquedigitale.exceptions.ClientNotFoundException;
import BK.binom.banquedigitale.exceptions.CompteBancaireNotFoundException;
import BK.binom.banquedigitale.exceptions.SoldeNotSufficentException;

import java.util.List;

public interface BankService {

    ClientDTO saveClient(ClientDTO clientDTO);

    CompteCourantDTO saveCompteCourantBancaire(double initialBalance, double decouvert, Long clientId)
            throws ClientNotFoundException;

    CompteEpargneDTO saveCompteEpargneBancaire(double initialBalance, double tauxInteret, Long clientId)
            throws ClientNotFoundException;

    List<ClientDTO> listClients();

    CompteBancaireDTO getCompteBancaire(String compteId) throws CompteBancaireNotFoundException;

    void debit(String compteId, double montant, String description)
            throws CompteBancaireNotFoundException, SoldeNotSufficentException;

    void credit(String compteId, double montant, String description)
            throws CompteBancaireNotFoundException;

    void virement(String compteIdSource, String compteIdDestination, double montant)
            throws CompteBancaireNotFoundException, SoldeNotSufficentException;

        void activateAccount(String accountId) throws CompteBancaireNotFoundException;
        void suspendAccount(String accountId) throws CompteBancaireNotFoundException;

    List<CompteBancaireDTO> listCompteBancaire();

    ClientDTO getClient(Long clientId) throws ClientNotFoundException;

    ClientDTO updateClient(ClientDTO clientDTO);

    void deleteClient(Long clientId) throws ClientNotFoundException;

    void activateClient(Long clientId) throws ClientNotFoundException;
    void suspendClient(Long clientId) throws ClientNotFoundException;

    List<AccountOperationDTO> accountHistory(String compteId)throws CompteBancaireNotFoundException;

    AccountHistoryDTO getAccountHistory(String compteId, int page, int size)
            throws CompteBancaireNotFoundException;

    List<ClientDTO> searchClients(String keyword);

    List<CompteBancaireDTO> getAccountsByClient(Long clientId) throws ClientNotFoundException;
    DashboardDTO getDashboardStats();

    DashboardDTO getDashboardStats(String period);
}


