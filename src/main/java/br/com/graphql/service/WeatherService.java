package br.com.graphql.service;

import br.com.graphql.config.OpenWeatherProperties;
import br.com.graphql.view.WeatherView;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class WeatherService {
    private final OpenWeatherProperties props;
    private final RestClient restClient;
    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public WeatherService(OpenWeatherProperties props) {
        this.props = props;
        // Configura timeouts do cliente HTTP
        org.springframework.http.client.SimpleClientHttpRequestFactory rf = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        rf.setConnectTimeout(props.getConnectTimeoutMs());
        rf.setReadTimeout(props.getReadTimeoutMs());

        this.restClient = RestClient.builder()
                .baseUrl(props.getBaseUrl())
                .requestFactory(rf)
                .build();
    }

    public WeatherView getWeatherForLocation(String location) {
        if (!StringUtils.hasText(props.getApiKey())) {
            throw new IllegalStateException("OpenWeather API key não configurada. Defina a variável de ambiente OPENWEATHER_API_KEY.");
        }
        if (!StringUtils.hasText(location)) {
            throw new IllegalArgumentException("Local (location) inválido");
        }

        // Normaliza input
        String normalized = location.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Local (location) inválido");
        }

        // Cache de curto prazo
        long now = System.currentTimeMillis();
        CacheEntry cached = cache.get(normalized);
        if (cached != null && cached.expiresAtMs > now) {
            return cached.view;
        }

        // Chamada usando city name em 'q' com retry simples para 5xx/timeouts
        Map<String, Object> response = null;
        int attempts = 0;
        int maxAttempts = Math.max(1, 1 + props.getRetryMaxAttempts());
        while (true) {
            attempts++;
            try {
                response = restClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/data/2.5/weather")
                                .queryParam("q", normalized)
                                .queryParam("appid", props.getApiKey())
                                .queryParam("units", props.getUnits())
                                .queryParam("lang", props.getLang())
                                .build())
                        .retrieve()
                        .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                            int status = res.getStatusCode().value();
                            String base = "Falha ao consultar OpenWeather (cliente): HTTP " + status;
                            String hint;
                            if (status == 401) {
                                hint = " – API key inválida/ausente. Verifique OPENWEATHER_API_KEY.";
                            } else if (status == 404) {
                                hint = " – cidade não encontrada para '" + normalized + "'.";
                            } else if (status == 429) {
                                hint = " – limite de requisições excedido. Aguarde e tente novamente.";
                            } else {
                                hint = "";
                            }
                            throw new IllegalStateException(base + hint);
                        })
                        .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                            throw new RetryableServerException("Falha ao consultar OpenWeather (servidor): HTTP " + res.getStatusCode());
                        })
                        .body(Map.class);
                break;
            } catch (RetryableServerException | ResourceAccessException ex) {
                if (attempts >= maxAttempts) {
                    throw new IllegalStateException(ex.getMessage(), ex);
                }
                try {
                    Thread.sleep((long) attempts * props.getRetryBackoffMs());
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Thread interrompida durante retry", ie);
                }
            }
        }

        WeatherView view = toView(response, normalized);
        cache.put(normalized, new CacheEntry(view, now + props.getCacheTtlSeconds() * 1000L));
        return view;
    }

    public WeatherView getWeatherByCoordinates(double lat, double lon) {
        if (!StringUtils.hasText(props.getApiKey())) {
            throw new IllegalStateException("OpenWeather API key não configurada. Defina a variável de ambiente OPENWEATHER_API_KEY.");
        }
        // validação de faixas válidas
        if (Double.isNaN(lat) || lat < -90.0 || lat > 90.0) {
            throw new IllegalArgumentException("Latitude inválida: deve estar entre -90 e 90");
        }
        if (Double.isNaN(lon) || lon < -180.0 || lon > 180.0) {
            throw new IllegalArgumentException("Longitude inválida: deve estar entre -180 e 180");
        }

        // chave de cache arredondando para 3 casas para aumentar taxa de acerto
        String key = String.format("latlon:%.3f,%.3f", lat, lon);

        long now = System.currentTimeMillis();
        CacheEntry cached = cache.get(key);
        if (cached != null && cached.expiresAtMs > now) {
            return cached.view;
        }

        Map<String, Object> response = null;
        int attempts = 0;
        int maxAttempts = Math.max(1, 1 + props.getRetryMaxAttempts());
        while (true) {
            attempts++;
            try {
                response = restClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/data/2.5/weather")
                                .queryParam("lat", lat)
                                .queryParam("lon", lon)
                                .queryParam("appid", props.getApiKey())
                                .queryParam("units", props.getUnits())
                                .queryParam("lang", props.getLang())
                                .build())
                        .retrieve()
                        .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                            int status = res.getStatusCode().value();
                            String base = "Falha ao consultar OpenWeather (cliente): HTTP " + status;
                            String hint;
                            if (status == 401) {
                                hint = " – API key inválida/ausente. Verifique OPENWEATHER_API_KEY.";
                            } else if (status == 404) {
                                hint = " – recurso não encontrado para as coordenadas informadas.";
                            } else if (status == 429) {
                                hint = " – limite de requisições excedido. Aguarde e tente novamente.";
                            } else {
                                hint = "";
                            }
                            throw new IllegalStateException(base + hint);
                        })
                        .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                            throw new RetryableServerException("Falha ao consultar OpenWeather (servidor): HTTP " + res.getStatusCode());
                        })
                        .body(Map.class);
                break;
            } catch (RetryableServerException | ResourceAccessException ex) {
                if (attempts >= maxAttempts) {
                    throw new IllegalStateException(ex.getMessage(), ex);
                }
                try {
                    Thread.sleep((long) attempts * props.getRetryBackoffMs());
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Thread interrompida durante retry", ie);
                }
            }
        }

        WeatherView view = toView(response, String.format("%.4f,%.4f", lat, lon));
        cache.put(key, new CacheEntry(view, now + props.getCacheTtlSeconds() * 1000L));
        return view;
    }

    @SuppressWarnings("unchecked")
    private WeatherView toView(Map<String, Object> body, String location) {
        if (body == null) {
            throw new IllegalStateException("Resposta vazia do OpenWeather");
        }
        Map<String, Object> main = (Map<String, Object>) body.get("main");
        List<Map<String, Object>> weatherArr = (List<Map<String, Object>>) body.get("weather");

        if (main == null || weatherArr == null || weatherArr.isEmpty()) {
            throw new IllegalStateException("Resposta inválida do OpenWeather");
        }

        Float temp = requireFloat(main.get("temp"), "temp");
        Float feels = requireFloat(main.get("feels_like"), "feels_like");
        Float tmin = requireFloat(main.get("temp_min"), "temp_min");
        Float tmax = requireFloat(main.get("temp_max"), "temp_max");
        Float hum = requireFloat(main.get("humidity"), "humidity");
        Object descObj = weatherArr.get(0).get("description");
        if (descObj == null) {
            throw new IllegalStateException("Resposta inválida do OpenWeather: campo 'description' ausente");
        }
        String desc = String.valueOf(descObj);

        return new WeatherView(temp, feels, tmin, tmax, hum, desc);
    }

    private Float toFloat(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.floatValue();
        try {
            return Float.parseFloat(v.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private Float requireFloat(Object v, String field) {
        Float f = toFloat(v);
        if (f == null) {
            throw new IllegalStateException("Resposta inválida do OpenWeather: campo '" + field + "' ausente ou inválido");
        }
        return f;
    }

    private static final class CacheEntry {
        final WeatherView view;
        final long expiresAtMs;

        CacheEntry(WeatherView view, long expiresAtMs) {
            this.view = view;
            this.expiresAtMs = expiresAtMs;
        }
    }

    private static final class RetryableServerException extends RuntimeException {
        RetryableServerException(String message) { super(message); }
    }
}
