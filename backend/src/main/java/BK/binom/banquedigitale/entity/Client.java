package BK.binom.banquedigitale.entity;

import javax.persistence.*;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;

import java.util.List;


@Entity
@Table(name = "clients")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Client {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private String email;

    @Temporal(TemporalType.TIMESTAMP)
    private java.util.Date createdAt;

@OneToMany(mappedBy = "client")
@JsonIgnore
private List<CompteBancaire> comptes;

    // Nom du fichier d'avatar stocké côté serveur (nullable)
    private String avatarFilename;

    @Enumerated(EnumType.STRING)
    private AccountStatus status = AccountStatus.ACTIVE;
} 
