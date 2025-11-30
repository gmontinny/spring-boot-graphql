package br.com.graphql.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record VenueInput(
        @NotBlank String name,
        @NotBlank String address,
        @NotBlank String location,
        @NotNull @Min(1) Integer capacity
) {}
