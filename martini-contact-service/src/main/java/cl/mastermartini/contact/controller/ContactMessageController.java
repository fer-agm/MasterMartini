package cl.mastermartini.contact.controller;

import cl.mastermartini.contact.dto.ContactMessageRequest;
import cl.mastermartini.contact.dto.ContactMessageResponse;
import cl.mastermartini.contact.model.ContactMessage;
import cl.mastermartini.contact.repository.ContactMessageRepository;
import cl.mastermartini.contact.security.AuthUser;
import cl.mastermartini.contact.security.JwtService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ContactMessageController {

    private final ContactMessageRepository repository;
    private final JwtService jwt;

    public ContactMessageController(ContactMessageRepository repository, JwtService jwt) {
        this.repository = repository;
        this.jwt = jwt;
    }

    /** Para comprobar rápidamente que el servicio está encendido. */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "martini-contact-service");
    }

    /** La app envía aquí el formulario de contacto (cualquier usuario con sesión iniciada). */
    @PostMapping("/contact-messages")
    public ResponseEntity<ContactMessageResponse> create(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody ContactMessageRequest request) {
        jwt.authenticate(authorization);
        ContactMessage saved = repository.save(
                new ContactMessage(request.name().trim(), request.email().trim(), request.message().trim()));
        return ResponseEntity
                .created(URI.create("/api/contact-messages/" + saved.getId()))
                .body(ContactMessageResponse.from(saved));
    }

    /** Marketing consulta aquí los mensajes recibidos (el más nuevo primero). Solo rol Marketing. */
    @GetMapping("/contact-messages")
    public List<ContactMessageResponse> list(@RequestHeader(value = "Authorization", required = false) String authorization) {
        jwt.requireRole(authorization, AuthUser.MARKETING);
        return repository.findAllByOrderByCreatedAtDescIdDesc().stream()
                .map(ContactMessageResponse::from)
                .toList();
    }

    @DeleteMapping("/contact-messages/{id}")
    public ResponseEntity<Void> delete(@RequestHeader(value = "Authorization", required = false) String authorization,
                                       @PathVariable Long id) {
        jwt.requireRole(authorization, AuthUser.MARKETING);
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
