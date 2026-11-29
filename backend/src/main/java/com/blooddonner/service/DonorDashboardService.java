package com.blooddonner.service;

import com.blooddonner.model.*;
import com.blooddonner.repo.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Service;

/** Data for the donor's own dashboard: profile card + paged donation history. */
@Service
public class DonorDashboardService {
    private final DonorRepository donors;
    private final ContactRepository contacts;
    private final ReceiverRepository receivers;
    private final DonorMatcher matcher;

    public DonorDashboardService(DonorRepository donors, ContactRepository contacts,
                                 ReceiverRepository receivers, DonorMatcher matcher) {
        this.donors = donors; this.contacts = contacts; this.receivers = receivers; this.matcher = matcher;
    }

    public Map<String, Object> profile(User user) {
        DonorProfile d = donors.findAll().stream().filter(x -> x.getUserId().equals(user.getId())).findFirst()
                .orElseThrow(() -> new ApiException(404, "আগে donor profile জমা দিন"));

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = matcher.availableFrom(d);          // last donation date + gap days
        boolean waiting = from != null && now.isBefore(from);
        long daysLeft = waiting
                ? Math.max(1, (long) Math.ceil(Duration.between(now, from).toMinutes() / 1440.0)) : 0;

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("username", user.getUsername());
        m.put("name", d.getName());
        m.put("bloodGroup", d.getBloodGroup());
        m.put("address", d.getAddress());
        m.put("area", d.getArea());
        m.put("phone", d.getPhone());
        m.put("available", d.isAvailable());
        m.put("donationCount", d.getDonationCount());
        m.put("lastDonation", d.getLastDonation() == null ? null : d.getLastDonation().toLocalDate().toString());
        m.put("nextDonationDate", from == null ? null : from.toLocalDate().toString());
        m.put("daysLeft", daysLeft);
        m.put("canDonateNow", !waiting);
        return m;
    }

    /** Confirmed donations only (the receiver pressed "রক্ত পেয়েছি"), newest first, one page at a time. */
    public Map<String, Object> history(User user, int page, int size) {
        List<ContactRequest> done = contacts.findAll().stream()
                .filter(c -> c.getDonorUserId().equals(user.getId()) && c.getStatus() == Status.DONATED)
                .sorted((a, b) -> donatedOn(b).compareTo(donatedOn(a)))
                .toList();

        int total = done.size();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) size));
        int safePage = Math.min(Math.max(page, 0), totalPages - 1);
        int from = safePage * size, to = Math.min(total, from + size);

        List<Map<String, Object>> items = new ArrayList<>();
        for (ContactRequest c : done.subList(from, to)) {
            ReceiverRequest r = c.getRequestId() == null ? null : receivers.findById(c.getRequestId()).orElse(null);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("contactId", c.getId());                                   // used to open the medical report
            m.put("patient", r != null ? r.getName() : c.getReceiverName());
            m.put("hospital", c.getHospital());
            m.put("area", r != null ? r.getArea() : null);
            m.put("bloodGroup", r != null ? r.getBloodGroup() : null);
            m.put("date", donatedOn(c).toLocalDate().toString());
            m.put("hasReport", r != null && r.getMedicalFile() != null);
            items.add(m);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("items", items);
        result.put("page", safePage);
        result.put("size", size);
        result.put("total", total);
        result.put("totalPages", totalPages);
        return result;
    }

    private LocalDateTime donatedOn(ContactRequest c) {
        return c.getDonatedAt() != null ? c.getDonatedAt() : c.getCreatedAt();   // old records have no donatedAt
    }
}