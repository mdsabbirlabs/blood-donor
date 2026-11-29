package com.blooddonner.service;

import java.util.*;

/** Who can donate to whom (same table as the info page). */
public final class BloodRules {
    private BloodRules() {}

    public static final List<String> GROUPS = List.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");
    public static final int MIN_AGE = 18, MAX_AGE = 60;

    public static final Map<String, List<String>> CAN_DONATE_TO = new LinkedHashMap<>();
    static {
        CAN_DONATE_TO.put("O-", GROUPS);
        CAN_DONATE_TO.put("O+", List.of("O+", "A+", "B+", "AB+"));
        CAN_DONATE_TO.put("A-", List.of("A-", "A+", "AB-", "AB+"));
        CAN_DONATE_TO.put("A+", List.of("A+", "AB+"));
        CAN_DONATE_TO.put("B-", List.of("B-", "B+", "AB-", "AB+"));
        CAN_DONATE_TO.put("B+", List.of("B+", "AB+"));
        CAN_DONATE_TO.put("AB-", List.of("AB-", "AB+"));
        CAN_DONATE_TO.put("AB+", List.of("AB+"));
    }

    public static boolean compatible(String donorGroup, String neededGroup) {
        return CAN_DONATE_TO.getOrDefault(donorGroup, List.of()).contains(neededGroup);
    }
}
