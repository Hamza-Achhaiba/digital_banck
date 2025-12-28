package BK.binom.banquedigitale.repository;

import BK.binom.banquedigitale.entity.AdminAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AdminAuditRepository extends JpaRepository<AdminAudit, Long> {
    Page<AdminAudit> findAllByOrderByActionDateDesc(Pageable pageable);
}
