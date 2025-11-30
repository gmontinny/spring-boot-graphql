package br.com.graphql.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UserInput(
        @NotBlank String name,
        @NotBlank @Email String email
) {}
