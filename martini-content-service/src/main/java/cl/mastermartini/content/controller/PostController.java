package cl.mastermartini.content.controller;

import cl.mastermartini.content.dto.PostRequest;
import cl.mastermartini.content.dto.PostResponse;
import cl.mastermartini.content.model.Post;
import cl.mastermartini.content.repository.PostRepository;
import cl.mastermartini.content.security.AccessPolicy;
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

/** Feed de inicio: publicaciones de Marketing visibles para todos los usuarios. */
@RestController
@RequestMapping("/api/posts")
public class PostController {
    private final PostRepository repository;
    private final AccessPolicy policy;

    public PostController(PostRepository repository, AccessPolicy policy) {
        this.repository = repository;
        this.policy = policy;
    }

    @GetMapping
    public List<PostResponse> list() {
        return repository.findAllByOrderByCreatedAtDesc().stream().map(PostResponse::from).toList();
    }

    @GetMapping("/{id}")
    public PostResponse get(@PathVariable Long id) {
        return PostResponse.from(find(id));
    }

    @PostMapping
    public ResponseEntity<PostResponse> create(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Valid @RequestBody PostRequest r) {
        policy.requireMarketing(policy.actor(userId, role));
        String author = (r.authorName() == null || r.authorName().isBlank()) ? "Marketing" : r.authorName().trim();
        Post saved = repository.save(new Post(r.title().trim(), r.body().trim(), orEmpty(r.videoUrl()), author,
                System.currentTimeMillis()));
        return ResponseEntity.created(URI.create("/api/posts/" + saved.getId())).body(PostResponse.from(saved));
    }

    @PutMapping("/{id}")
    public PostResponse update(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Valid @RequestBody PostRequest r) {
        policy.requireMarketing(policy.actor(userId, role));
        Post post = find(id);
        post.update(r.title().trim(), r.body().trim(), orEmpty(r.videoUrl()));
        return PostResponse.from(repository.save(post));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        policy.requireMarketing(policy.actor(userId, role));
        repository.delete(find(id));
        return ResponseEntity.noContent().build();
    }

    private Post find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Publicación no encontrada"));
    }

    private static String orEmpty(String s) { return s == null ? "" : s.trim(); }
}
