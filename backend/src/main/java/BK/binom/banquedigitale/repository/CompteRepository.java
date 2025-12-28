package BK.binom.banquedigitale.repository;

import BK.binom.banquedigitale.entity.CompteBancaire;
import org.springframework.data.jpa.repository.JpaRepository;
import BK.binom.banquedigitale.entity.Client;
import java.util.List;

public interface CompteRepository extends JpaRepository<CompteBancaire, String> {
  List<CompteBancaire> findByClient(Client client);

  List<CompteBancaire> findByDateCreationBetween(java.util.Date start, java.util.Date end);
}