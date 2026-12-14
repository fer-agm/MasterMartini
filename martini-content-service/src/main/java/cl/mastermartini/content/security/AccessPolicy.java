package cl.mastermartini.content.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Reglas de negocio de quién puede escribir. La identidad sale de un token JWT firmado, validado por
 * {@link JwtVerifier}: el cliente ya no puede declararse otro rol.
 */
@Component
public class AccessPolicy {
    public static final String CLIENT = "CLIENT";
    public static final String CHEF = "CHEF";
    public static final String MARKETING = "MARKETING";

    private final JwtVerifier jwt;

    public AccessPolicy(JwtVerifier jwt) {
        this.jwt = jwt;
    }

    /** Identifica a quien llama (401 si el token falta o no es válido). */
    public Actor actor(String authorization) {
        return jwt.authenticate(authorization);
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
