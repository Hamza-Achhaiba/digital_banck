package BK.binom.banquedigitale;

import BK.binom.banquedigitale.entity.Client;
import BK.binom.banquedigitale.entity.User;
import BK.binom.banquedigitale.repository.ClientRepository;
import BK.binom.banquedigitale.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // Initialiser un compte administrateur par défaut s'il est absent
        if (!userRepository.existsByEmail("admin1@local.test")) {
            User admin = new User();
            admin.setEmail("admin1@local.test");
            admin.setPassword(passwordEncoder.encode("Admin2025"));
            admin.setNom("Admin Principal");
            admin.setRoles(Set.of("ROLE_ADMIN"));
            userRepository.save(admin);
            System.out.println("Compte administrateur ajouté : admin1@local.test / Admn2025");
        }
        if (!userRepository.existsByEmail("admin2@local.test")) {
            User admin = new User();
            admin.setEmail("admin2@local.test");
            admin.setPassword(passwordEncoder.encode("Admin2025"));
            admin.setNom("Administrateur Secondaire");
            admin.setRoles(Set.of("ROLE_ADMIN"));
            userRepository.save(admin);
            System.out.println("Compte administrateur ajouté : admin2@local.test / Admin2025");
        }

        // Générer un compte utilisateur pour chaque client dépourvu d'utilisateur
        for (Client client : clientRepository.findAll()) {
            String clientEmail = client.getEmail();
            if (!userRepository.existsByEmail(clientEmail)) {
                User userClient = new User();
                userClient.setEmail(clientEmail);
                userClient.setPassword(passwordEncoder.encode("Client2025")); // Mot de passe initial par défaut
                userClient.setNom(client.getNom());
                userClient.setRoles(Set.of("ROLE_CLIENT"));
                userClient.setClient(client);
                userRepository.save(userClient);
                System.out.println("Utilisateur client initialisé : " + clientEmail + " / Client2025");
            }
        }
    }
}