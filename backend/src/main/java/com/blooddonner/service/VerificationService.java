package com.blooddonner.service;

import com.blooddonner.model.*;
import com.blooddonner.repo.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class VerificationService {
    private final DonorRepository donors;
    private final UserRepository users;
    private final Notifier notifier;

    public VerificationService(DonorRepository donors, UserRepository users, Notifier notifier) {
        this.donors = donors; this.users = users; this.notifier = notifier;
    }

    public List<DonorProfile> byStatus(Status s) {
        return donors.findAll().stream().filter(d -> d.getStatus() == s).toList();
    }

    public Map<String, Long> stats() {
        List<DonorProfile> all = donors.findAll();
        Map<String, Long> m = new LinkedHashMap<>();
        m.put("total", all.stream().filter(d -> d.getStatus() == Status.APPROVED).count());
        for (Status s : List.of(Status.PENDING, Status.APPROVED, Status.REJECTED))
            m.put(s.name().toLowerCase(), all.stream().filter(d -> d.getStatus() == s).count());
        return m;
    }

    private DonorProfile pending(String id) {
        DonorProfile d = donors.findById(id).orElseThrow(() -> new ApiException(404, "Profile à¦ªà¦¾à¦“à¦¯à¦¼à¦¾ à¦¯à¦¾à¦¯à¦¼à¦¨à¦¿"));
        if (d.getStatus() != Status.PENDING) throw new ApiException(409, "à¦à¦‡ profile à¦†à¦—à§‡à¦‡ à¦¯à¦¾à¦šà¦¾à¦‡ à¦¹à¦¯à¦¼à§‡à¦›à§‡");
        return d;
    }

    public void approve(String id) {
        DonorProfile d = pending(id);
        d.setStatus(Status.APPROVED);
        donors.save(d);
        notifier.notifyUser(d.getUserId(), "à¦…à¦­à¦¿à¦¨à¦¨à§à¦¦à¦¨! à¦†à¦ªà¦¨à¦¾à¦° donor profile à¦…à¦¨à§à¦®à§‹à¦¦à¦¿à¦¤ à¦¹à¦¯à¦¼à§‡à¦›à§‡à¥¤ à¦à¦–à¦¨ à¦†à¦ªà¦¨à¦¿ search-à¦ à¦¦à§‡à¦–à¦¾ à¦¯à¦¾à¦¬à§‡à¦¨à¥¤");
    }

    public void reject(String id, String reason) {
        if (reason == null || reason.isBlank()) throw new ApiException(400, "à¦¬à¦¾à¦¤à¦¿à¦²à§‡à¦° à¦•à¦¾à¦°à¦£ à¦²à¦¿à¦–à¦¤à§‡ à¦¹à¦¬à§‡");
        DonorProfile d = pending(id);
        d.setStatus(Status.REJECTED);
        d.setRejectReason(reason.trim());
        donors.save(d);
        notifier.notifyUser(d.getUserId(), "à¦†à¦ªà¦¨à¦¾à¦° donor profile à¦¬à¦¾à¦¤à¦¿à¦² à¦¹à¦¯à¦¼à§‡à¦›à§‡à¥¤ à¦•à¦¾à¦°à¦£: " + reason.trim() + "à¥¤ à¦ à¦¿à¦• à¦•à¦°à§‡ à¦†à¦¬à¦¾à¦° à¦œà¦®à¦¾ à¦¦à¦¿à¦¨à¥¤");
    }

    public List<Map<String, Object>> userList() {
    List<Map<String, Object>> out = new ArrayList<>();

    for (User u : users.findAll()) {
        if (u.getRole().equals("ADMIN")) continue;

        Map<String, Object> m = new LinkedHashMap<>();

        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("phone", u.getPhone());
        m.put("blocked", u.isBlocked());
        m.put("accountType", u.getAccountType());

        if (u instanceof Hospital h) {
            m.put("orgName", h.getOrgName());
            m.put("verified", h.isVerified());
        }

        if ("DONOR".equals(u.getAccountType())) {
            DonorProfile d = donors.findAll().stream()
                    .filter(profile -> Objects.equals(profile.getUserId(), u.getId()))
                    .findFirst()
                    .orElse(null);

            if (d != null) {
                m.put("donorStatus", d.getStatus().name());
                m.put("nidSubmitted", d.getNidFile() != null && !d.getNidFile().isBlank());
                m.put("medicalSubmitted", d.getMedicalFile() != null && !d.getMedicalFile().isBlank());
                m.put("rejectReason", d.getRejectReason());
            } else {
                m.put("donorStatus", "NOT_SUBMITTED");
                m.put("nidSubmitted", false);
                m.put("medicalSubmitted", false);
            }
        }

        out.add(m);
    }

    return out;
}

public void sendVerificationReminder(String userId) {
    User u = users.findById(userId)
            .orElseThrow(() -> new ApiException(404, "User not found"));

    if (!"DONOR".equals(u.getAccountType())) {
        throw new ApiException(400, "This account is not a donor");
    }

    DonorProfile d = donors.findAll().stream()
            .filter(profile -> Objects.equals(profile.getUserId(), userId))
            .findFirst()
            .orElse(null);

    if (d != null && d.getStatus() == Status.APPROVED) {
        throw new ApiException(400, "This donor is already approved");
    }

    String message =
            "আপনার Blood Donner account এখনো যাচাই সম্পন্ন হয়নি। "
            + "অনুগ্রহ করে সঠিক NID এবং Medical Report জমা দিয়ে "
            + "আপনার donor profile verification সম্পন্ন করুন।";

    notifier.notifyUser(userId, message);
}

    public void setHospitalVerified(String userId, boolean verified) {
    if (verified) throw new ApiException(400, "à¦¯à¦¾à¦šà¦¾à¦‡ à¦•à¦°à¦¤à§‡ à¦¹à¦²à§‡ à¦¹à¦¾à¦¸à¦ªà¦¾à¦¤à¦¾à¦²à¦•à§‡ document à¦œà¦®à¦¾ à¦¦à¦¿à¦¤à§‡ à¦¹à¦¬à§‡ à¦à¦¬à¦‚ Approve à¦•à¦°à¦¤à§‡ à¦¹à¦¬à§‡");
    User u = users.findById(userId).orElseThrow(() -> new ApiException(404, "User à¦ªà¦¾à¦“à¦¯à¦¼à¦¾ à¦¯à¦¾à¦¯à¦¼à¦¨à¦¿"));
    if (!(u instanceof Hospital h)) throw new ApiException(400, "à¦à¦Ÿà¦¿ à¦¹à¦¾à¦¸à¦ªà¦¾à¦¤à¦¾à¦²à§‡à¦° à¦…à§à¦¯à¦¾à¦•à¦¾à¦‰à¦¨à§à¦Ÿ à¦¨à¦¯à¦¼");
    h.setVerified(false);
    h.setVerifyStatus("NONE");
    users.save(h);
    notifier.notifyUser(userId, "à¦†à¦ªà¦¨à¦¾à¦° à¦¯à¦¾à¦šà¦¾à¦‡à¦•à¦°à¦£ à¦¬à¦¾à¦¤à¦¿à¦² à¦•à¦°à¦¾ à¦¹à¦¯à¦¼à§‡à¦›à§‡à¥¤ à¦ªà§à¦°à¦¯à¦¼à§‹à¦œà¦¨à§‡ à¦¨à¦¤à§à¦¨ document à¦œà¦®à¦¾ à¦¦à¦¿à¦¨à¥¤");
}

    public void setBlocked(String userId, boolean blocked) {
        User u = users.findById(userId).orElseThrow(() -> new ApiException(404, "User à¦ªà¦¾à¦“à¦¯à¦¼à¦¾ à¦¯à¦¾à¦¯à¦¼à¦¨à¦¿"));
        if (u.getRole().equals("ADMIN")) throw new ApiException(400, "Admin à¦¬à§à¦²à¦• à¦•à¦°à¦¾ à¦¯à¦¾à¦¬à§‡ à¦¨à¦¾");
        u.setBlocked(blocked);
        users.save(u);
    }
}

