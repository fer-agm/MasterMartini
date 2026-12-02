package cl.mastermartini.contact.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(min = 3, max = 80) @Pattern(regexp = "^[\\p{L} ]*$", message = "El nombre solo admite letras y espacios") String name,
        @NotBlank @Size(max = 120) @Pattern(regexp = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "Formato de correo inválido") String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Pattern(regexp = "CLIENT|CHEF|MARKETING") String role,
        @NotBlank @Size(max = 30) String phone,
        @Size(max = 15) String rut,
        @Size(max = 60) String businessType,
        @Size(max = 30) String businessSize,
        @Size(max = 50) String accessCode) { }