package cl.mastermartini.content.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Receta publicada por un Chef o por Marketing. createdAt es epoch en milisegundos (igual que la app). */
@Entity
@Table(name = "recipes")
public class Recipe {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)  private String title;
    @Column(nullable = false, length = 60)   private String category;
    @Column(nullable = false, length = 1000) private String description;
    @Column(nullable = false, length = 4000) private String ingredients;
    @Column(nullable = false, length = 8000) private String steps;
    @Column(nullable = false, length = 300)  private String videoUrl = "";
    @Column(nullable = false)                private Long authorId;
    @Column(nullable = false, length = 80)   private String authorName;
    @Column(nullable = false)                private long createdAt;

    protected Recipe() { }

    public Recipe(String title, String category, String description, String ingredients, String steps,
                  String videoUrl, Long authorId, String authorName, long createdAt) {
        this.title = title;
        this.category = category;
        this.description = description;
        this.ingredients = ingredients;
        this.steps = steps;
        this.videoUrl = videoUrl;
        this.authorId = authorId;
        this.authorName = authorName;
        this.createdAt = createdAt;
    }

    public void update(String title, String category, String description, String ingredients, String steps, String videoUrl) {
        this.title = title;
        this.category = category;
        this.description = description;
        this.ingredients = ingredients;
        this.steps = steps;
        this.videoUrl = videoUrl;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getIngredients() { return ingredients; }
    public String getSteps() { return steps; }
    public String getVideoUrl() { return videoUrl; }
    public Long getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public long getCreatedAt() { return createdAt; }
}
