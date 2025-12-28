package BK.binom.banquedigitale.dtos;

import lombok.Data;
import BK.binom.banquedigitale.entity.AccountStatus;
import java.util.Date;

@Data
public class CompteBancaireDTO {
    private String id;
    private String type; // "COURANT" ou "EPARGNE"
    private double balance;
    private Date createdAt;
    private AccountStatus status;
    private ClientDTO clientdto; // Commun aux deux types de comptes
}