package com.blooddonner.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import org.springframework.stereotype.Service;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** OpenStreetMap Nominatim reverse geocoding: GPS -> area name (free, no key). */
@Service
public class GeoService {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public String areaName(double lat, double lng) {
        if (lat < -90 || lat > 90 || lng < -180 || lng > 180) throw new ApiException(400, "লোকেশন ঠিক নয়");
        try {
            String url = String.format(Locale.ROOT,
                    "https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=14&accept-language=bn&lat=%f&lon=%f", lat, lng);
            HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8))
                    .header("User-Agent", "BloodDonnerStudentProject/1.0").build();   // required by Nominatim
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) return "";
            JsonNode a = mapper.readTree(res.body()).path("address");
            List<String> parts = new ArrayList<>();
            addFirst(parts, a, "suburb", "neighbourhood", "city_district", "town", "village", "county");
            addFirst(parts, a, "city", "state_district", "state");
            return String.join(", ", parts);
        } catch (Exception e) { return ""; }   // the user can still type the area manually
    }

    /** Typed area name -> coordinates (Bangladesh only). null if not found. */
public double[] forward(String query) {
    if (query == null || query.isBlank()) return null;
    try {
        String url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&countrycodes=bd&q="
                + URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8))
                .header("User-Agent", "BloodDonnerStudentProject/1.0").build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) return null;
        JsonNode first = mapper.readTree(res.body()).path(0);
        if (first.isMissingNode()) return null;
        return new double[]{first.path("lat").asDouble(), first.path("lon").asDouble()};
    } catch (Exception e) { return null; }
}

    private void addFirst(List<String> out, JsonNode a, String... keys) {
        for (String k : keys) {
            String v = a.path(k).asText("");
            if (!v.isBlank() && !out.contains(v)) { out.add(v); return; }
        }
    }
}
