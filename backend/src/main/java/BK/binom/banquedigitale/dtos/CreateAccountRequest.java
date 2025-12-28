package BK.binom.banquedigitale.dtos;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.PositiveOrZero;

@Data
public class CreateAccountRequest {

    @NotBlank
    private String type; // "COURANT" or "EPARGNE"

    @NotNull
    @PositiveOrZero
    private Double initialBalance;

        // Optionnel pour compte courant
    private Double overdraft;

        // Optionnel pour compte épargne
    private Double interestRate;
}
