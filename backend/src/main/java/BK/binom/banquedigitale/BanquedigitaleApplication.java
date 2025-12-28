package BK.binom.banquedigitale;

import BK.binom.banquedigitale.dtos.ClientDTO;
import BK.binom.banquedigitale.dtos.CompteBancaireDTO;
import BK.binom.banquedigitale.dtos.CompteCourantDTO;
import BK.binom.banquedigitale.dtos.CompteEpargneDTO;
import BK.binom.banquedigitale.exceptions.ClientNotFoundException;
import BK.binom.banquedigitale.exceptions.CompteBancaireNotFoundException;
import BK.binom.banquedigitale.exceptions.SoldeNotSufficentException;
import BK.binom.banquedigitale.service.BankService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;
import java.util.stream.Stream;

@SpringBootApplication
public class BanquedigitaleApplication {

    public static void main(String[] args) {
        System.out.println("Démarrage de l'application...");
        SpringApplication.run(BanquedigitaleApplication.class, args);
        System.out.println("Application démarrée avec succès.");
    }

    @Bean
    CommandLineRunner start(BankService bankService) {
        return args -> {

            // Prévention : éviter la duplication des données de démonstration
            if (!bankService.listClients().isEmpty()) {
                System.out.println("Initialisation de données ignorée : enregistrements existants détectés");
                return;
            }

            // Initialisation des clients de démonstration
            Stream.of("Ossama", "Ahmed", "najim").forEach(name -> {
                ClientDTO clientDTO = new ClientDTO();
                clientDTO.setNom(name);
                clientDTO.setEmail(name + "@example.local");
                bankService.saveClient(clientDTO);
            });

            // Génération de comptes pour chaque client
            bankService.listClients().forEach(client -> {
                try {
                    bankService.saveCompteCourantBancaire(
                            Math.random() * 88000,
                            78900,
                            client.getId()
                    );
                    bankService.saveCompteEpargneBancaire(
                            Math.random() * 120460,
                            5.5,
                            client.getId()
                    );
                } catch (ClientNotFoundException e) {
                    e.printStackTrace();
                }
            });

            // Simuler des opérations aléatoires sur les comptes
            List<CompteBancaireDTO> comptes = bankService.listCompteBancaire();
            for (CompteBancaireDTO compte : comptes) {
                for (int i = 0; i < 10; i++) {
                    String compteId;

                    if (compte instanceof CompteEpargneDTO) {
                        compteId = ((CompteEpargneDTO) compte).getId();
                    } else {
                        compteId = ((CompteCourantDTO) compte).getId();
                    }

                    try {
                        bankService.credit(
                            compteId,
                            10060 + Math.random() * 1985000,
                            "Crédit automatique"
                        );
                        bankService.debit(
                            compteId,
                            1000 + Math.random() * 90,
                            "Débit automatique"
                        );
                    } catch (CompteBancaireNotFoundException | SoldeNotSufficentException e) {
                        e.printStackTrace();
                    }
                }
            }
        };
    }
}
