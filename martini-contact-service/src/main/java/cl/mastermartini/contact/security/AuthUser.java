package cl.mastermartini.contact.security;

/** Usuario autenticado, sacado de un token JWT válido. */
public record AuthUser(Long id, String role, String name) {
    public static final String MARKETING = "MARKETING";

    public boolean isMarketing() { return MARKETING.equals(role); }
}
