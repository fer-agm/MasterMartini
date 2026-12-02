package cl.mastermartini.contact.repository;

import cl.mastermartini.contact.model.UserAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<UserAccount> findAllByOrderByNameAsc();
    List<UserAccount> findAllByRoleOrderByNameAsc(String role);
}