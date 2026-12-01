package com.blooddonner.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/** CORS as a servlet filter, so even rejected requests (e.g. too-big uploads) still carry the CORS headers. */
@Configuration
public class CorsConfig {
    @Bean
    public CorsFilter corsFilter(@Value("${app.cors-origins:http://localhost:5173}") String origins) {
        CorsConfiguration config = new CorsConfiguration();
        for (String o : origins.split("\\s*,\\s*"))
            if (!o.isBlank()) config.addAllowedOriginPattern(o.trim().replaceAll("/+$", ""));   // a trailing "/" is ignored
        config.addAllowedOriginPattern("https://*.vercel.app");   // every Vercel URL of this project
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return new CorsFilter(source);
    }
}