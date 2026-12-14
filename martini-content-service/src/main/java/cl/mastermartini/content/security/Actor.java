package cl.mastermartini.content.security;

/** Quién hace la solicitud, según su token JWT. */
public record Actor(Long id, String role, String name) {
    public boolean isMarketing() { return AccessPolicy.MARKETING.equals(role); }
    public boolean isClient() { return AccessPolicy.CLIENT.equals(role); }
}
