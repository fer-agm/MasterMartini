package cl.mastermartini.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST/PUT /api/recipes. Las reglas replican las del formulario de la app. */
public record RecipeRequest(
        @NotBlank(message = "El título es obligatorio")
        @Size(min = 3, max = 120, message = "El título debe tener entre 3 y 120 caracteres") String title,
        @NotBlank(message = "La categoría es obligatoria")
        @Size(max = 60, message = "La categoría admite hasta 60 caracteres") String category,
        @NotBlank(message = "La descripción es obligatoria")
        @Size(min = 10, max = 1000, message = "La descripción debe tener entre 10 y 1000 caracteres") String description,
        @NotBlank(message = "Los ingredientes son obligatorios")
        @Size(min = 5, max = 4000, message = "Los ingredientes deben tener entre 5 y 4000 caracteres") String ingredients,
        @NotBlank(message = "Los pasos son obligatorios")
        @Size(min = 10, max = 8000, message = "Los pasos deben tener entre 10 y 8000 caracteres") String steps,
        @Size(max = 300, message = "El enlace admite hasta 300 caracteres") String videoUrl,
        @Size(max = 80, message = "El nombre del autor admite hasta 80 caracteres") String authorName) { }
