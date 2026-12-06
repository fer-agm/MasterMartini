package cl.mastermartini.content.dto;

import cl.mastermartini.content.model.Post;

public record PostResponse(Long id, String title, String body, String videoUrl, String authorName, long createdAt) {
    public static PostResponse from(Post p) {
        return new PostResponse(p.getId(), p.getTitle(), p.getBody(), p.getVideoUrl(), p.getAuthorName(), p.getCreatedAt());
    }
}
