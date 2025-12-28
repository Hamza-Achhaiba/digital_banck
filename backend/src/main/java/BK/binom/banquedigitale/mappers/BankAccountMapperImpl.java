package BK.binom.banquedigitale.mappers;

import BK.binom.banquedigitale.dtos.AccountOperationDTO;
import BK.binom.banquedigitale.dtos.ClientDTO;
import BK.binom.banquedigitale.dtos.CompteCourantDTO;
import BK.binom.banquedigitale.dtos.CompteEpargneDTO;
import BK.binom.banquedigitale.entity.Client;
import BK.binom.banquedigitale.entity.CompteCourant;
import BK.binom.banquedigitale.entity.CompteEpargne;
import BK.binom.banquedigitale.entity.Operation;
import BK.binom.banquedigitale.dtos.*;
import BK.binom.banquedigitale.entity.*;
import org.springframework.stereotype.Service;

@Service
public class BankAccountMapperImpl {

    // ----- Client (DTO ↔ Entité) -----
    public ClientDTO fromClient(Client client) {
        ClientDTO dto = new ClientDTO();
        dto.setId(client.getId());
        dto.setNom(client.getNom());
        dto.setEmail(client.getEmail());
        dto.setAvatarFilename(client.getAvatarFilename());
        // status is computed in the service layer (depends on accounts)
        return dto;
    }

    public Client fromClientDTO(ClientDTO dto) {
        Client client = new Client();
        client.setId(dto.getId());
        client.setNom(dto.getNom());
        client.setEmail(dto.getEmail());
        client.setAvatarFilename(dto.getAvatarFilename());
        // status is computed and not directly written from DTO
        return client;
    }

    // ----- Compte Épargne (mapping) -----
    public CompteEpargneDTO fromCompteEpargne(CompteEpargne compte) {
        CompteEpargneDTO dto = new CompteEpargneDTO();
        dto.setId(compte.getId());
        dto.setBalance(compte.getSolde());
        dto.setCreatedAt(compte.getDateCreation());
        dto.setInterestRate(compte.getTauxInteret());
        dto.setStatus(compte.getStatus());
        dto.setType("EPARGNE");
        // Correction : employer clientdto au lieu de customerDTO
        if (compte.getClient() != null) {
            dto.setClientdto(fromClient(compte.getClient()));
        }
        return dto;
    }

    public CompteEpargne fromCompteEpargneDTO(CompteEpargneDTO dto) {
        CompteEpargne compte = new CompteEpargne();
        compte.setId(dto.getId());
        compte.setSolde(dto.getBalance());
        compte.setDateCreation(dto.getCreatedAt());
        compte.setTauxInteret(dto.getInterestRate());
        compte.setStatus(dto.getStatus());
        if (dto.getClientdto() != null) {
            compte.setClient(fromClientDTO(dto.getClientdto()));
        }
        return compte;
    }

    // ----- Compte Courant (mapping) -----
    public CompteCourantDTO fromCompteCourant(CompteCourant compte) {
        CompteCourantDTO dto = new CompteCourantDTO();
        dto.setId(compte.getId());
        dto.setBalance(compte.getSolde());
        dto.setCreatedAt(compte.getDateCreation());
        dto.setOverDraft(compte.getDecouvert());
        dto.setStatus(compte.getStatus());
        dto.setType("COURANT");
        if (compte.getClient() != null) {
            dto.setClientdto(fromClient(compte.getClient()));
        }
        return dto;
    }

    public CompteCourant fromCompteCourantDTO(CompteCourantDTO dto) {
        CompteCourant compte = new CompteCourant();
        compte.setId(dto.getId());
        compte.setSolde(dto.getBalance());
        compte.setDateCreation(dto.getCreatedAt());
        compte.setDecouvert(dto.getOverDraft());
        compte.setStatus(dto.getStatus());
        if (dto.getClientdto() != null) {
            compte.setClient(fromClientDTO(dto.getClientdto()));
        }
        return compte;
    }

    // ----- Opération (mapping) -----
    public AccountOperationDTO fromOperation(Operation operation) {
        AccountOperationDTO dto = new AccountOperationDTO();
        dto.setId(operation.getId());
        dto.setAmount(operation.getMontant());
        dto.setOperationDate(operation.getDateOp());
        dto.setType(operation.getType());
        dto.setDescription(operation.getDescription());
        return dto;
    }
}