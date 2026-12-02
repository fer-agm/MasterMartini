package cl.mastermartini.contact.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record QuizRequest(@NotNull @Size(max = 2000) String answers) { }