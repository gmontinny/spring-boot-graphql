package br.com.graphql.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "openweather")
public class OpenWeatherProperties {
    private String apiKey;
    private String baseUrl = "https://api.openweathermap.org";
    private String units = "metric";
    private String lang = "pt_br";
    private int connectTimeoutMs = 2000; // 2s
    private int readTimeoutMs = 5000;    // 5s
    private int cacheTtlSeconds = 60;    // 60s
    private int retryMaxAttempts = 2;    // tentativas adicionais em 5xx/timeout
    private int retryBackoffMs = 300;    // backoff incremental base

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getUnits() { return units; }
    public void setUnits(String units) { this.units = units; }

    public String getLang() { return lang; }
    public void setLang(String lang) { this.lang = lang; }

    public int getConnectTimeoutMs() { return connectTimeoutMs; }
    public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }

    public int getReadTimeoutMs() { return readTimeoutMs; }
    public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }

    public int getCacheTtlSeconds() { return cacheTtlSeconds; }
    public void setCacheTtlSeconds(int cacheTtlSeconds) { this.cacheTtlSeconds = cacheTtlSeconds; }

    public int getRetryMaxAttempts() { return retryMaxAttempts; }
    public void setRetryMaxAttempts(int retryMaxAttempts) { this.retryMaxAttempts = retryMaxAttempts; }

    public int getRetryBackoffMs() { return retryBackoffMs; }
    public void setRetryBackoffMs(int retryBackoffMs) { this.retryBackoffMs = retryBackoffMs; }
}
