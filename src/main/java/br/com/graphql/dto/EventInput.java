package br.com.graphql.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record EventInput(
        @NotBlank String name,
        @NotBlank String description,
        @NotBlank String eventDate,
        @NotBlank String category,
        String imageUrl,
        @NotNull Integer venueId,
        @NotEmpty List<Integer> artistIds
) {}
