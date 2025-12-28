package BK.binom.banquedigitale.entity;


import javax.persistence.*;

import lombok.*;
import java.util.Date;
import java.util.List;


@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type",length = 4)
@Data
@NoArgsConstructor
@AllArgsConstructor
public abstract class CompteBancaire {
    @Id
    private String id;
    private Date dateCreation;
    private double solde;
    @Enumerated(EnumType.STRING)
    @Column(name = "statut") // conserve le nom de colonne existant pour compatibilité
    private AccountStatus status = AccountStatus.ACTIVE;
    private String devise;

    @ManyToOne
    private Client client;
    @OneToMany(mappedBy = "compte",fetch = FetchType.LAZY)
    private List<Operation> operations;

    }
