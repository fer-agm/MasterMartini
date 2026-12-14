package cl.mastermartini.contact.controller;

import cl.mastermartini.contact.dto.LoginRequest;
import cl.mastermartini.contact.dto.QuizRequest;
import cl.mastermartini.contact.dto.RegisterRequest;
import cl.mastermartini.contact.dto.UserResponse;
import cl.mastermartini.contact.model.UserAccount;
import cl.mastermartini.contact.repository.UserAccountRepository;
import cl.mastermartini.contact.security.AuthUser;
import cl.mastermartini.contact.security.JwtService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * register y login son públicos y devuelven un token JWT.
 * El resto exige "Authorization: Bearer <token>":
 *   GET /api/users            -> solo Marketing (contiene correo, teléfono y RUT)
 *   PUT /api/users/{id}/quiz  -> solo el propio usuario
 */
@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserAccountRepository repository;
    private final JwtService jwt;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String chefCode;
    private final String marketingCode;

    public UserController(UserAccountRepository repository, JwtService jwt,
                          @Value("${martini.access-codes.chef}") String chefCode,
                          @Value("${martini.access-codes.marketing}") String marketingCode) {
        this.repository = repository;
        this.jwt = jwt;
        this.chefCode = chefCode;
        this.marketingCode = marketingCode;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        String expected = switch (r.role()) {
            case "CHEF" -> chefCode;
            case "MARKETING" -> marketingCode;
            default -> null;
        };
        if (expected != null && !expected.equals(r.accessCode()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Código de acceso incorrecto");
        if (repository.existsByEmailIgnoreCase(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya está registrado");
        boolean client = r.role().equals("CLIENT");
        UserAccount saved = repository.save(new UserAccount(
                r.name().trim(), email, encoder.encode(r.password()), r.role(), r.phone().trim(),
                client && r.rut() != null ? r.rut().trim() : "",
                client && r.businessType() != null ? r.businessType() : "",
                client && r.businessSize() != null ? r.businessSize() : ""));
        return ResponseEntity.created(URI.create("/api/users/" + saved.getId()))
                .body(UserResponse.from(saved).withToken(jwt.issue(saved)));
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest r) {
        UserAccount u = repository.findByEmailIgnoreCase(r.email().trim()).orElse(null);
        if (u == null || !encoder.matches(r.password(), u.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        return UserResponse.from(u).withToken(jwt.issue(u));
    }

    @GetMapping
    public List<UserResponse> list(@RequestHeader(value = "Authorization", required = false) String authorization,
                                   @RequestParam(required = false) String role) {
        jwt.requireRole(authorization, AuthUser.MARKETING);
        List<UserAccount> users = (role == null)
                ? repository.findAllByOrderByNameAsc()
                : repository.findAllByRoleOrderByNameAsc(role);
        return users.stream().map(UserResponse::from).toList();
    }

    @PutMapping("/{id}/quiz")
    public UserResponse saveQuiz(@RequestHeader(value = "Authorization", required = false) String authorization,
                                 @PathVariable Long id, @Valid @RequestBody QuizRequest r) {
        AuthUser caller = jwt.authenticate(authorization);
        if (!caller.id().equals(id))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes modificar tu propia encuesta");
        UserAccount u = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        u.setQuizAnswers(r.answers());
        return UserResponse.from(repository.save(u));
    }
}
