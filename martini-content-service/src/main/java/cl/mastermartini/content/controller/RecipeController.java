package cl.mastermartini.content.controller;

import cl.mastermartini.content.dto.RecipeRequest;
import cl.mastermartini.content.dto.RecipeResponse;
import cl.mastermartini.content.model.Recipe;
import cl.mastermartini.content.repository.RecipeRepository;
import cl.mastermartini.content.security.AccessPolicy;
import cl.mastermartini.content.security.Actor;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Todas las rutas exigen "Authorization: Bearer <token>" (el que entrega el login). */
@RestController
@RequestMapping("/api/recipes")
public class RecipeController {
    private final RecipeRepository repository;
    private final AccessPolicy policy;

    public RecipeController(RecipeRepository repository, AccessPolicy policy) {
        this.repository = repository;
        this.policy = policy;
    }

    /** Todas las recetas, las más nuevas primero (la app la consulta cada pocos segundos). */
    @GetMapping
    public List<RecipeResponse> list(@RequestHeader(value = "Authorization", required = false) String authorization) {
        policy.actor(authorization);
        return repository.findAllByOrderByCreatedAtDesc().stream().map(RecipeResponse::from).toList();
    }

    @GetMapping("/{id}")
    public RecipeResponse get(@RequestHeader(value = "Authorization", required = false) String authorization,
                              @PathVariable Long id) {
        policy.actor(authorization);
        return RecipeResponse.from(find(id));
    }

    @PostMapping
    public ResponseEntity<RecipeResponse> create(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @Valid @RequestBody RecipeRequest r) {
        Actor actor = policy.actor(authorization);
        policy.requireCanCreateRecipe(actor);
        String author = (actor.name() == null || actor.name().isBlank()) ? "Anónimo" : actor.name();
        Recipe saved = repository.save(new Recipe(
                r.title().trim(), r.category().trim(), r.description().trim(), r.ingredients().trim(), r.steps().trim(),
                orEmpty(r.videoUrl()), actor.id(), author, System.currentTimeMillis()));
        return ResponseEntity.created(URI.create("/api/recipes/" + saved.getId())).body(RecipeResponse.from(saved));
    }

    @PutMapping("/{id}")
    public RecipeResponse update(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long id, @Valid @RequestBody RecipeRequest r) {
        Actor actor = policy.actor(authorization);
        Recipe recipe = find(id);
        policy.requireCanManageRecipe(actor, recipe.getAuthorId());
        // Se conservan id, autor y fecha de creación
        recipe.update(r.title().trim(), r.category().trim(), r.description().trim(), r.ingredients().trim(),
                r.steps().trim(), orEmpty(r.videoUrl()));
        return RecipeResponse.from(repository.save(recipe));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long id) {
        Actor actor = policy.actor(authorization);
        Recipe recipe = find(id);
        policy.requireCanManageRecipe(actor, recipe.getAuthorId());
        repository.delete(recipe);
        return ResponseEntity.noContent().build();
    }

    private Recipe find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Receta no encontrada"));
    }

    private static String orEmpty(String s) { return s == null ? "" : s.trim(); }
}
