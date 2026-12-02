package cl.mastermartini.contact.controller;

import cl.mastermartini.contact.dto.ContactMessageRequest;
import cl.mastermartini.contact.dto.ContactMessageResponse;
import cl.mastermartini.contact.model.ContactMessage;
import cl.mastermartini.contact.repository.ContactMessageRepository;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ContactMessageController {

    private final ContactMessageRepository repository;

    public ContactMessageController(ContactMessageRepository repository) {
        this.repository = repository;
    }

    /** Para comprobar rápidamente que el servicio está encendido. */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "martini-contact-service");
    }

    /** La app envía aquí el formulario de contacto. */
    @PostMapping("/contact-messages")
    public ResponseEntity<ContactMessageResponse> create(@Valid @RequestBody ContactMessageRequest request) {
        ContactMessage saved = repository.save(
                new ContactMessage(request.name().trim(), request.email().trim(), request.message().trim()));
        return ResponseEntity
                .created(URI.create("/api/contact-messages/" + saved.getId()))
                .body(ContactMessageResponse.from(saved));
    }

    /** Marketing consulta aquí los mensajes recibidos (el más nuevo primero). */
    @GetMapping("/contact-messages")
    public List<ContactMessageResponse> list() {
        return repository.findAllByOrderByCreatedAtDescIdDesc().stream()
                .map(ContactMessageResponse::from)
                .toList();
    }

    @DeleteMapping("/contact-messages/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
