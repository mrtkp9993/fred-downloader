package com.example.freddownloader;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

public class FredClient {
    static final String BASE_URL = "https://api.stlouisfed.org/fred";

    private final String apiKey;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public FredClient(String apiKey) {
        this(apiKey, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build(), new ObjectMapper());
    }

    FredClient(String apiKey, HttpClient httpClient, ObjectMapper objectMapper) {
        this.apiKey = apiKey;
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    public List<FredSeries> searchSeries(String query) throws FredException {
        Map<String, String> params = defaultParams();
        params.put("search_text", query);
        params.put("limit", "100");
        params.put("order_by", "popularity");
        params.put("sort_order", "desc");

        JsonNode root = getJson("/series/search", params);
        List<FredSeries> results = new ArrayList<>();
        for (JsonNode node : root.path("seriess")) {
            results.add(parseSeries(node));
        }
        return results;
    }

    public FredSeries getSeries(String seriesId) throws FredException {
        Map<String, String> params = defaultParams();
        params.put("series_id", seriesId);

        JsonNode root = getJson("/series", params);
        JsonNode series = root.path("seriess").isArray() && !root.path("seriess").isEmpty()
                ? root.path("seriess").get(0)
                : null;
        if (series == null) {
            throw new FredException("No metadata returned for series " + seriesId + ".");
        }
        return parseSeries(series);
    }

    public ObservationResult getObservations(ObservationRequest request) throws FredException {
        FredSeries series = getSeries(request.seriesId());

        Map<String, String> params = defaultParams();
        params.put("series_id", request.seriesId());
        addIfPresent(params, "units", request.units());
        addIfPresent(params, "frequency", request.frequency());
        if (request.frequency() != null && !request.frequency().isBlank()) {
            addIfPresent(params, "aggregation_method", request.aggregationMethod());
        }
        addIfPresent(params, "sort_order", request.sortOrder());

        JsonNode root = getJson("/series/observations", params);
        List<FredObservation> observations = new ArrayList<>();
        for (JsonNode node : root.path("observations")) {
            LocalDate date = LocalDate.parse(text(node, "date"));
            String rawValue = text(node, "value");
            observations.add(new FredObservation(date, rawValue, parseDouble(rawValue)));
        }
        return new ObservationResult(series, request, observations);
    }

    URI buildUri(String path, Map<String, String> params) {
        StringBuilder builder = new StringBuilder(BASE_URL).append(path).append('?');
        boolean first = true;
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isBlank()) {
                continue;
            }
            if (!first) {
                builder.append('&');
            }
            builder.append(encode(entry.getKey())).append('=').append(encode(entry.getValue()));
            first = false;
        }
        return URI.create(builder.toString());
    }

    private JsonNode getJson(String path, Map<String, String> params) throws FredException {
        URI uri = buildUri(path, params);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json")
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = objectMapper.readTree(response.body());
            if (response.statusCode() >= 400 || root.has("error_code")) {
                String error = root.path("error_message").asText("FRED request failed with HTTP " + response.statusCode());
                throw new FredException(error);
            }
            return root;
        } catch (IOException exception) {
            throw new FredException("Unable to read FRED response.", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new FredException("FRED request was interrupted.", exception);
        }
    }

    private Map<String, String> defaultParams() {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("api_key", apiKey);
        params.put("file_type", "json");
        return params;
    }

    private static FredSeries parseSeries(JsonNode node) {
        return new FredSeries(
                text(node, "id"),
                text(node, "title"),
                text(node, "frequency"),
                text(node, "units"),
                text(node, "seasonal_adjustment"),
                text(node, "observation_start"),
                text(node, "observation_end"),
                text(node, "last_updated"),
                node.path("popularity").asInt(0),
                text(node, "notes")
        );
    }

    private static void addIfPresent(Map<String, String> params, String key, String value) {
        if (value != null && !value.isBlank()) {
            params.put(key, value);
        }
    }

    private static String text(JsonNode node, String fieldName) {
        return node.path(fieldName).asText("");
    }

    private static OptionalDouble parseDouble(String value) {
        try {
            return OptionalDouble.of(Double.parseDouble(value));
        } catch (NumberFormatException exception) {
            return OptionalDouble.empty();
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
