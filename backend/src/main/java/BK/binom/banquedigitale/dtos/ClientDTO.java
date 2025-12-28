package BK.binom.banquedigitale.dtos;

import lombok.Data;
import BK.binom.banquedigitale.entity.ClientStatus;


@Data
public class ClientDTO {

    private Long id;
    private String nom;
    private String email;
    private String avatarFilename; // nullable

    private ClientStatus status;
} 
