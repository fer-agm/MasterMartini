package cl.mastermartini.content.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Publicación del feed de inicio (solo Marketing puede crearla). */
@Entity
@Table(name = "posts")
public class Post {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)  private String title;
    @Column(nullable = false, length = 4000) private String body;
    @Column(nullable = false, length = 300)  private String videoUrl = "";
    @Column(nullable = false, length = 80)   private String authorName;
    @Column(nullable = false)                private long createdAt;

    protected Post() { }

    public Post(String title, String body, String videoUrl, String authorName, long createdAt) {
        this.title = title;
        this.body = body;
        this.videoUrl = videoUrl;
        this.authorName = authorName;
        this.createdAt = createdAt;
    }

    public void update(String title, String body, String videoUrl) {
        this.title = title;
        this.body = body;
        this.videoUrl = videoUrl;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getVideoUrl() { return videoUrl; }
    public String getAuthorName() { return authorName; }
    public long getCreatedAt() { return createdAt; }
}
