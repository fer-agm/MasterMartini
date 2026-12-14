package cl.mastermartini.contact.security;

import cl.mastermartini.contact.model.UserAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Emite y valida los tokens JWT (HS256). El login entrega el token y la app lo envía en
 * "Authorization: Bearer ...". El servicio de contenido valida el mismo token con el mismo secreto.
 * El secreto NO está en el código: viene de la configuración (variable de entorno en producción).
 */
@Component
public class JwtService {
    public static final String ISSUER = "martini-contact-service";

    private final SecretKey key;
    private final JwtParser parser;
    private final long ttlMillis;

    public JwtService(@Value("${martini.jwt.secret}") String secret,
                      @Value("${martini.jwt.ttl-minutes:720}") long ttlMinutes) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32)
            throw new IllegalStateException("martini.jwt.secret debe tener al menos 32 caracteres");
        this.key = Keys.hmacShaKeyFor(bytes);
        this.parser = Jwts.parser().verifyWith(key).requireIssuer(ISSUER).build();
        this.ttlMillis = ttlMinutes * 60_000L;
    }

    public String issue(UserAccount u) {
        return issue(u.getId(), u.getRole(), u.getName());
    }

    public String issue(Long id, String role, String name) {
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(id))
                .claim("role", role)
                .claim("name", name)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(ttlMillis)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /** Devuelve quién llama o lanza 401 si falta el token, está alterado o expiró. */
    public AuthUser authenticate(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer "))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Falta iniciar sesión");
        try {
            Claims c = parser.parseSignedClaims(authorization.substring(7).trim()).getPayload();
            return new AuthUser(Long.valueOf(c.getSubject()), c.get("role", String.class), c.get("name", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión inválida o expirada");
        }
    }

    /** Autentica y exige el rol indicado (403 si es otro). */
    public AuthUser requireRole(String authorization, String role) {
        AuthUser user = authenticate(authorization);
        if (!role.equals(user.role()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para esta acción");
        return user;
    }
}
