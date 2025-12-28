package BK.binom.banquedigitale.dtos;

import lombok.Data;
import BK.binom.banquedigitale.entity.TypeOp;
import BK.binom.banquedigitale.entity.*;

import java.util.Date;

@Data
public class AccountOperationDTO {
    private Long id;
    private Date operationDate;
    private double amount;
    private TypeOp type;
    private String description;
}