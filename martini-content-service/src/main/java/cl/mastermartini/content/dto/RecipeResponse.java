package cl.mastermartini.content.dto;

import cl.mastermartini.content.model.Recipe;

public record RecipeResponse(Long id, String title, String category, String description, String ingredients,
                             String steps, String videoUrl, Long authorId, String authorName, long createdAt) {
    public static RecipeResponse from(Recipe r) {
        return new RecipeResponse(r.getId(), r.getTitle(), r.getCategory(), r.getDescription(), r.getIngredients(),
                r.getSteps(), r.getVideoUrl(), r.getAuthorId(), r.getAuthorName(), r.getCreatedAt());
    }
}
