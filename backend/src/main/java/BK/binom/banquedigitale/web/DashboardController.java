package BK.binom.banquedigitale.web;

import lombok.AllArgsConstructor;
import BK.binom.banquedigitale.dtos.DashboardDTO;
import BK.binom.banquedigitale.service.BankService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@AllArgsConstructor
@CrossOrigin(origins = "*")
@RequestMapping("/api")
public class DashboardController {

    private final BankService bankService;

    @GetMapping("/dashboard/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public DashboardDTO getDashboardStats(@RequestParam(name = "period", required = false) String period) {
        if (period == null || period.isBlank()) {
            return bankService.getDashboardStats();
        }
        return bankService.getDashboardStats(period);
    }
}
