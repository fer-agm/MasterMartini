package cl.mastermartini.content.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Valida el token que emitió martini-contact-service al iniciar sesión (firma, emisor y expiración).
 * Este servicio solo VERIFICA: comparte el secreto pero no emite tokens.
 */
@Component
public class JwtVerifier {
    public static final String ISSUER = "martini-contact-service";
    private static final Set<String> ROLES = Set.of("CLIENT", "CHEF", "MARKETING");

    private final JwtParser parser;

    public JwtVerifier(@Value("${martini.jwt.secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32)
            throw new IllegalStateException("martini.jwt.secret debe tener al menos 32 caracteres");
        SecretKey key = Keys.hmacShaKeyFor(bytes);
        this.parser = Jwts.parser().verifyWith(key).requireIssuer(ISSUER).build();
    }

    /** Devuelve quién llama o lanza 401 si falta el token, está alterado, expiró o trae un rol desconocido. */
    public Actor authenticate(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer "))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Falta iniciar sesión");
        try {
            Claims c = parser.parseSignedClaims(authorization.substring(7).trim()).getPayload();
            String role = c.get("role", String.class);
            if (role == null || !ROLES.contains(role))
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión inválida");
            return new Actor(Long.valueOf(c.getSubject()), role, c.get("name", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión inválida o expirada");
        }
    }
}
