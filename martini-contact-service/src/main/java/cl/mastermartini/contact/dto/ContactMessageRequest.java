package cl.mastermartini.contact.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos que envía la app. Las reglas son las mismas que valida el formulario de Android. */
public record ContactMessageRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
        @Pattern(regexp = "^[\\p{L} ]*$", message = "El nombre solo admite letras y espacios")
        String name,

        @NotBlank(message = "El correo es obligatorio")
        @Size(max = 120, message = "El correo es demasiado largo")
        @Pattern(regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "Formato de correo inválido")
        String email,

        @NotBlank(message = "El mensaje es obligatorio")
        @Size(min = 10, max = 2000, message = "El mensaje debe tener entre 10 y 2000 caracteres")
        String message
) { }
