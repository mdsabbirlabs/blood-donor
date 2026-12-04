package com.blooddonner.service;

import com.blooddonner.model.*;
import com.blooddonner.repo.UserRepository;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;

/** Hospital blood stock: the hospital updates it, logged-in users can see it, low stock alerts nearby donors. */
@Service
public class StockService {
    public static final int LOW = 5;                        // 0 = OUT, 1..LOW = LOW, more = OK
    private static final double ALERT_RADIUS_KM = 20;
    private static final int MAX_DONORS_ALERTED = 30;
    private static final long ALERT_COOLDOWN_HOURS = 24;    // each donor gets this hospital/group alert at most once per 24 hours
    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final UserRepository users;
    private final DonorMatcher matcher;
    private final LocationService location;
    private final Notifier notifier;

    public StockService(UserRepository users, DonorMatcher matcher, LocationService location, Notifier notifier) {
        this.users = users; this.matcher = matcher; this.location = location; this.notifier = notifier;
    }

    private Hospital hospital(User u) {
        if (!(u instanceof Hospital h)) throw new ApiException(403, "শুধু হাসপাতালের অ্যাকাউন্ট এটি করতে পারবে");
        return h;
    }

    public static String level(int units) { return units <= 0 ? "OUT" : units <= LOW ? "LOW" : "OK"; }

    /** The hospital's own dashboard data. */
    public Map<String, Object> mine(User u) {
        Hospital h = hospital(u);
        Map<String, Integer> stock = new LinkedHashMap<>();
        Map<String, String> levels = new LinkedHashMap<>();
        for (String g : BloodRules.GROUPS) {
            int n = h.getStock().getOrDefault(g, 0);
            stock.put(g, n); levels.put(g, level(n));
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orgName", h.getOrgName()); m.put("area", h.getArea()); m.put("verified", h.isVerified());
        m.put("stock", stock); m.put("levels", levels); m.put("updatedAt", h.getStockUpdatedAt()); m.put("low", LOW);
        return m;
    }

    public void setLocation(User u, Double lat, Double lng, String area) {
        Hospital h = hospital(u);
        if (area == null || area.isBlank()) throw new ApiException(400, "এলাকা দিতে হবে");
        double[] p = location.resolveArea(lat, lng, area);
        h.setArea(area.trim()); h.setLat(p[0]); h.setLng(p[1]);
        users.save(h);
    }

    /** Saves the new numbers. If a group just dropped to LOW (or OUT), nearby donors are alerted. */
    public Map<String, Object> update(User u, Map<String, Integer> body) {
        Hospital h = hospital(u);
        Map<String, Integer> old = new LinkedHashMap<>(h.getStock());
        Map<String, Integer> next = new LinkedHashMap<>();
        for (String g : BloodRules.GROUPS) {
            Integer v = body.get(g);
            if (v == null) v = old.getOrDefault(g, 0);
            if (v < 0 || v > 999) throw new ApiException(400, g + " গ্রুপের সংখ্যা ০ থেকে ৯৯৯ এর মধ্যে হতে হবে");
            next.put(g, v);
        }
        h.setStock(next);
        h.setStockUpdatedAt(LocalDateTime.now().format(SHOW));

        Map<String, Integer> alerted = new LinkedHashMap<>();
        boolean canAlert = h.isVerified() && !h.isBlocked() && h.getLat() != null && h.getLng() != null;
        if (canAlert) {
            // Send immediately whenever the updated stock is low. Per-donor cooldown prevents duplicates.
            for (String g : BloodRules.GROUPS) {
                if (next.get(g) <= LOW) {
                    int n = alertDonors(h, g, next.get(g));
                    if (n > 0) alerted.put(g, n);
                }
            }
        }
        users.save(h);
        return Map.of("saved", true, "alerted", alerted);
    }

    /** Re-check low stock every five minutes. A donor is notified again only after their 24-hour cooldown. */
    @Scheduled(fixedDelay = 5 * 60 * 1000L, initialDelay = 60 * 1000L)
    public void sendDailyLowStockReminders() {
        for (User user : users.findAll()) {
            if (!(user instanceof Hospital h) || !h.isVerified() || h.isBlocked()
                    || h.getLat() == null || h.getLng() == null) continue;

            boolean changed = false;
            for (String group : BloodRules.GROUPS) {
                int units = h.getStock().getOrDefault(group, 0);
                if (units <= LOW) {
                    int sent = alertDonors(h, group, units);
                    if (sent > 0) changed = true;
                }
            }
            if (changed) users.save(h);
        }
    }

    private int alertDonors(Hospital h, String group, int units) {

        ReceiverRequest need = new ReceiverRequest();           // only used to reuse the donor matcher
        need.setUserId(h.getId()); need.setBloodGroup(group);
        need.setLat(h.getLat()); need.setLng(h.getLng());

        int sent = 0;
        LocalDateTime now = LocalDateTime.now();
        for (DonorMatcher.Candidate c : matcher.eligible(need)) {   // approved, compatible, available, nearest first
            if (c.km() > ALERT_RADIUS_KM || sent >= MAX_DONORS_ALERTED) break;

            // Keep a separate timestamp for each donor + blood group in this hospital.
            String alertKey = group + "::" + c.donor().getUserId();
            String last = h.getLastAlert().get(alertKey);
            if (last != null) {
                try {
                    if (LocalDateTime.parse(last).isAfter(now.minusHours(ALERT_COOLDOWN_HOURS))) continue;
                } catch (java.time.format.DateTimeParseException ignored) {
                    // Ignore malformed legacy timestamps and allow the alert.
                }
            }

            notifier.notifyUser(c.donor().getUserId(),
                    "🏥 " + h.getOrgName() + " (" + h.getArea() + ") এ " + group + " রক্ত কমে গেছে (এখন " + units
                    + " ব্যাগ)। রক্ত দিতে পারলে হাসপাতালে যোগাযোগ করুন। ঠিকানা ও ফোন 'রক্তের মজুদ' পাতায় আছে।");
            h.getLastAlert().put(alertKey, now.toString());
            sent++;
        }
        return sent;
    }

    /** Public board: only verified hospitals. */
    public List<Map<String, Object>> board() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (User u : users.findAll()) {
            if (!(u instanceof Hospital h) || !h.isVerified() || h.isBlocked()) continue;
            List<Map<String, Object>> rows = new ArrayList<>();
            for (String g : BloodRules.GROUPS) {
                int n = h.getStock().getOrDefault(g, 0);
                rows.add(Map.of("group", g, "units", n, "level", level(n)));
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", h.getId()); m.put("orgName", h.getOrgName()); m.put("area", h.getArea());
            m.put("phone", h.getPhone()); m.put("updatedAt", h.getStockUpdatedAt()); m.put("stock", rows);
            out.add(m);
        }
        out.sort((a, b) -> String.valueOf(a.get("orgName")).compareTo(String.valueOf(b.get("orgName"))));
        return out;
    }
}