package cl.mastermartini.contact.dto;

import cl.mastermartini.contact.model.UserAccount;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

/** token solo viaja en las respuestas de registro e inicio de sesión (en las listas no aparece). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserResponse(Long id, String name, String email, String role, String phone, String rut,
                           String businessType, String businessSize, String quizAnswers, Instant createdAt,
                           String token) {
    public static UserResponse from(UserAccount u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.getPhone(), u.getRut(),
                u.getBusinessType(), u.getBusinessSize(), u.getQuizAnswers(), u.getCreatedAt(), null);
    }

    public UserResponse withToken(String token) {
        return new UserResponse(id, name, email, role, phone, rut, businessType, businessSize, quizAnswers, createdAt, token);
    }
}
