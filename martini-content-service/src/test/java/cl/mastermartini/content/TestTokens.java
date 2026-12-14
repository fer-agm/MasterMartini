package cl.mastermartini.content;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;

/** Fabrica tokens como los que emite martini-contact-service (mismo secreto de pruebas). */
final class TestTokens {
    /** Debe ser igual a martini.jwt.secret de src/test/resources/application.properties */
    static final String SECRET = "test-secret-for-unit-tests-0123456789-abcdef";

    private TestTokens() { }

    static String bearer(long id, String role, String name) {
        return "Bearer " + build(SECRET, "martini-contact-service", id, role, name, Instant.now().plusSeconds(3600));
    }

    /** Token firmado con OTRO secreto: el servicio debe rechazarlo. */
    static String forged(long id, String role) {
        return "Bearer " + build("otro-secreto-distinto-de-32-caracteres-o-mas-xyz", "martini-contact-service", id, role, "Intruso",
                Instant.now().plusSeconds(3600));
    }

    /** Token válido pero vencido. */
    static String expired(long id, String role) {
        return "Bearer " + build(SECRET, "martini-contact-service", id, role, "Vencido", Instant.now().minusSeconds(60));
    }

    private static String build(String secret, String issuer, long id, String role, String name, Instant expiration) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(id))
                .claim("role", role)
                .claim("name", name)
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(expiration))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }
}
