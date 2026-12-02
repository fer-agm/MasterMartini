package cl.mastermartini.contact.repository;

import cl.mastermartini.contact.model.ContactMessage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {
    /** Del mensaje más nuevo al más antiguo (si hay empate de hora, gana el id mayor). */
    List<ContactMessage> findAllByOrderByCreatedAtDescIdDesc();
}
