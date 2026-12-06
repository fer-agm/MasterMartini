package cl.mastermartini.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST/PUT /api/posts. */
public record PostRequest(
        @NotBlank(message = "El título es obligatorio")
        @Size(min = 3, max = 120, message = "El título debe tener entre 3 y 120 caracteres") String title,
        @NotBlank(message = "El mensaje es obligatorio")
        @Size(min = 10, max = 4000, message = "El mensaje debe tener entre 10 y 4000 caracteres") String body,
        @Size(max = 300, message = "El enlace admite hasta 300 caracteres") String videoUrl,
        @Size(max = 80, message = "El nombre del autor admite hasta 80 caracteres") String authorName) { }
