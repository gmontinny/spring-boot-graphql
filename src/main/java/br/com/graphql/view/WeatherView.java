package br.com.graphql.view;

public record WeatherView(
        Float temp,
        Float feels_like,
        Float temp_min,
        Float temp_max,
        Float humidity,
        String description
) {}
