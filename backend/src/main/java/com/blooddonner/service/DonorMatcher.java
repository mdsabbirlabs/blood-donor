package com.blooddonner.service;

import com.blooddonner.model.*;
import com.blooddonner.repo.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class DonorMatcher {
    /** What a receiver may see. Phone and exact address are NOT here (privacy). */
    public record DonorView(String id, String name, String bloodGroup, String area, double distanceKm,
                            boolean availableNow, String availableFrom) {}
    public record MatchResult(List<DonorView> nearby, List<DonorView> far, List<DonorView> unavailable, int approvedDonors) {}

    private final DonorRepository donors;
    private final UserRepository users;
    private final LocationService location;
    private final int gapDays;
    private final double nearbyKm;

    public DonorMatcher(DonorRepository donors, UserRepository users, LocationService location,
                        @Value("${donor.gap-days:120}") int gapDays,
                        @Value("${donor.nearby-km:20}") double nearbyKm) {
        this.donors = donors; this.users = users; this.location = location;
        this.gapDays = gapDays; this.nearbyKm = nearbyKm;
    }

    public int getGapDays() { return gapDays; }
    public double getNearbyKm() { return nearbyKm; }

    /** available date = last donation date + gap */
    public LocalDateTime availableFrom(DonorProfile d) {
        return d.getLastDonation() == null ? null : d.getLastDonation().plusDays(gapDays);
    }
    private boolean availableNow(DonorProfile d) {
        LocalDateTime from = availableFrom(d);
        return d.isAvailable() && (from == null || !LocalDateTime.now().isBefore(from));
    }

    public record Candidate(DonorProfile donor, double km) {}

    /** Donors who can give blood right now (approved, compatible, available), nearest first. Used by SOS. */
    public List<Candidate> eligible(ReceiverRequest req) {
        Set<String> blocked = new HashSet<>();
        users.findAll().stream().filter(User::isBlocked).forEach(u -> blocked.add(u.getId()));
        List<Candidate> out = new ArrayList<>();
        for (DonorProfile d : donors.findAll()) {
            if (d.getStatus() != Status.APPROVED || blocked.contains(d.getUserId())) continue;
            if (d.getUserId().equals(req.getUserId())) continue;
            if (!BloodRules.compatible(d.getBloodGroup(), req.getBloodGroup()) || !availableNow(d)) continue;
            out.add(new Candidate(d, location.distanceKm(req.getLat(), req.getLng(), d.getLat(), d.getLng())));
        }
        out.sort(Comparator.comparingDouble(Candidate::km));
        return out;
    }

    public MatchResult match(ReceiverRequest req) {
        Set<String> blocked = new HashSet<>();
        users.findAll().stream().filter(User::isBlocked).forEach(u -> blocked.add(u.getId()));

        List<DonorView> nearby = new ArrayList<>(), far = new ArrayList<>(), unavailable = new ArrayList<>();
        int approved = 0;
        for (DonorProfile d : donors.findAll()) {
            if (d.getStatus() != Status.APPROVED || blocked.contains(d.getUserId())) continue;
            if (d.getUserId().equals(req.getUserId())) continue;
            approved++;
            if (!BloodRules.compatible(d.getBloodGroup(), req.getBloodGroup())) continue;

            double km = Math.round(location.distanceKm(req.getLat(), req.getLng(), d.getLat(), d.getLng()) * 10) / 10.0;
            LocalDateTime from = availableFrom(d);
            boolean now = availableNow(d);
            String fromText = (!now && d.isAvailable() && from != null) ? from.toLocalDate().toString() : null;
            DonorView v = new DonorView(d.getId(), d.getName(), d.getBloodGroup(), d.getArea(), km, now, fromText);

            if (!now) unavailable.add(v);
            else if (km <= nearbyKm) nearby.add(v);
            else far.add(v);
        }
        Comparator<DonorView> byDistance = Comparator.comparingDouble(DonorView::distanceKm);
        nearby.sort(byDistance); far.sort(byDistance); unavailable.sort(byDistance);
        return new MatchResult(nearby, far, unavailable, approved);
    }
}
