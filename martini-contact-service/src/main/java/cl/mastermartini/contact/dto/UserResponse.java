package cl.mastermartini.contact.dto;

import cl.mastermartini.contact.model.UserAccount;
import java.time.Instant;

public record UserResponse(Long id, String name, String email, String role, String phone, String rut,
                           String businessType, String businessSize, String quizAnswers, Instant createdAt) {
    public static UserResponse from(UserAccount u) {
        return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.getPhone(), u.getRut(),
                u.getBusinessType(), u.getBusinessSize(), u.getQuizAnswers(), u.getCreatedAt());
    }
}