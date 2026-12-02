package cl.mastermartini.contact.dto;

import cl.mastermartini.contact.model.ContactMessage;
import java.time.Instant;

/** Lo que el servicio devuelve a la app. */
public record ContactMessageResponse(Long id, String name, String email, String message, Instant createdAt) {

    public static ContactMessageResponse from(ContactMessage m) {
        return new ContactMessageResponse(m.getId(), m.getName(), m.getEmail(), m.getMessage(), m.getCreatedAt());
    }
}
