package com.blooddonner.service;

import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class LocationService {
    /** Manual fallback: division headquarters (approximate). */
    private static final Map<String, double[]> DIVISIONS = Map.of(

            "ঢাকা", new double[]{23.8103, 90.4125}, "চট্টগ্রাম", new double[]{22.3569, 91.7832},
            "রাজশাহী", new double[]{24.3745, 88.6042}, "খুলনা", new double[]{22.8456, 89.5403},
            "বরিশাল", new double[]{22.7010, 90.3535}, "সিলেট", new double[]{24.8949, 91.8687},
            "রংপুর", new double[]{25.7439, 89.2752}, "ময়মনসিংহ", new double[]{24.7471, 90.4203});

    private final GeoService geo;
public LocationService(GeoService geo) { this.geo = geo; }

/** GPS point if given, otherwise look the typed area up on the map. */
public double[] resolveArea(Double lat, Double lng, String area) {
    if (lat != null && lng != null) return new double[]{lat, lng};
    double[] p = geo.forward(area);
    if (p == null) throw new ApiException(400,
            "এই এলাকা খুঁজে পাওয়া যায়নি। 📍 বাটনে চেপে অবস্থান নিন, অথবা এলাকার নাম আরও স্পষ্ট করে লিখুন (যেমন: মিরপুর, ঢাকা)");
    return p;
}

    /** Haversine formula: distance in km between two lat/lng points. */
    public double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    /** Real GPS if given, otherwise the chosen division. */
    public double[] resolve(Double lat, Double lng, String division) {
        if (lat != null && lng != null) return new double[]{lat, lng};
        double[] d = division == null ? null : DIVISIONS.get(division);
        if (d == null) throw new ApiException(400, "লোকেশন দিন: GPS চালু করুন অথবা বিভাগ নির্বাচন করুন");
        return d;
    }
}
