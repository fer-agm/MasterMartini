package cl.mastermartini.content.security;

import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Reglas de negocio de quién puede escribir. La app envía X-User-Id y X-User-Role.
 *
 * OJO: sin tokens (JWT) estas cabeceras las declara el propio cliente, así que sirven para hacer
 * cumplir las reglas del negocio, pero NO son seguridad real. Para producción hay que validar un
 * token firmado emitido por martini-contact-service (login).
 */
@Component
public class AccessPolicy {
    public static final String CLIENT = "CLIENT";
    public static final String CHEF = "CHEF";
    public static final String MARKETING = "MARKETING";
    private static final Set<String> ROLES = Set.of(CLIENT, CHEF, MARKETING);

    public record Actor(Long id, String role) {
        public boolean isMarketing() { return MARKETING.equals(role); }
        public boolean isClient() { return CLIENT.equals(role); }
    }

    public Actor actor(Long userId, String role) {
        if (userId == null || role == null || role.isBlank())
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Falta identificar al usuario");
        String normalized = role.trim().toUpperCase();
        if (!ROLES.contains(normalized))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Rol desconocido");
        return new Actor(userId, normalized);
    }

    /** Chef y Marketing crean recetas; los clientes no. */
    public void requireCanCreateRecipe(Actor actor) {
        if (actor.isClient())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Los clientes no pueden crear recetas");
    }

    /** Editar o borrar una receta: Marketing, o el autor (Chef). */
    public void requireCanManageRecipe(Actor actor, Long authorId) {
        boolean author = !actor.isClient() && actor.id().equals(authorId);
        if (!actor.isMarketing() && !author)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo Marketing o el autor pueden modificar esta receta");
    }

    /** El feed lo administra solo Marketing. */
    public void requireMarketing(Actor actor) {
        if (!actor.isMarketing())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo Marketing puede administrar las publicaciones");
    }
}
