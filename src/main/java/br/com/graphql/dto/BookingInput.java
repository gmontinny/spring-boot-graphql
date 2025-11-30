package br.com.graphql.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record BookingInput(
        @NotNull Integer eventId,
        @NotEmpty List<@NotNull @Min(1) Integer> seats,
        @NotNull Integer userId
) {}
