package BK.binom.banquedigitale.dtos;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String email;
    private String nom;
    private List<String> roles;
    private Long clientId; // null pour ADMIN
}