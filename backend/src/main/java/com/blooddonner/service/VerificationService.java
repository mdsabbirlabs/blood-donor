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
        m.put("total", (long) all.size());
        for (Status s : List.of(Status.PENDING, Status.APPROVED, Status.REJECTED))
            m.put(s.name().toLowerCase(), all.stream().filter(d -> d.getStatus() == s).count());
        return m;
    }

    private DonorProfile pending(String id) {
        DonorProfile d = donors.findById(id).orElseThrow(() -> new ApiException(404, "Profile পাওয়া যায়নি"));
        if (d.getStatus() != Status.PENDING) throw new ApiException(409, "এই profile আগেই যাচাই হয়েছে");
        return d;
    }

    public void approve(String id) {
        DonorProfile d = pending(id);
        d.setStatus(Status.APPROVED);
        donors.save(d);
        notifier.notifyUser(d.getUserId(), "অভিনন্দন! আপনার donor profile অনুমোদিত হয়েছে। এখন আপনি search-এ দেখা যাবেন।");
    }

    public void reject(String id, String reason) {
        if (reason == null || reason.isBlank()) throw new ApiException(400, "বাতিলের কারণ লিখতে হবে");
        DonorProfile d = pending(id);
        d.setStatus(Status.REJECTED);
        d.setRejectReason(reason.trim());
        donors.save(d);
        notifier.notifyUser(d.getUserId(), "আপনার donor profile বাতিল হয়েছে। কারণ: " + reason.trim() + "। ঠিক করে আবার জমা দিন।");
    }

    public List<Map<String, Object>> userList() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (User u : users.findAll()) {
            if (u.getRole().equals("ADMIN")) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId()); m.put("username", u.getUsername()); m.put("phone", u.getPhone());
            m.put("blocked", u.isBlocked()); m.put("accountType", u.getAccountType());
            if (u instanceof Hospital h) { m.put("orgName", h.getOrgName()); m.put("verified", h.isVerified()); }
            out.add(m);
        }
        return out;
    }

    public void setHospitalVerified(String userId, boolean verified) {
    if (verified) throw new ApiException(400, "যাচাই করতে হলে হাসপাতালকে document জমা দিতে হবে এবং Approve করতে হবে");
    User u = users.findById(userId).orElseThrow(() -> new ApiException(404, "User পাওয়া যায়নি"));
    if (!(u instanceof Hospital h)) throw new ApiException(400, "এটি হাসপাতালের অ্যাকাউন্ট নয়");
    h.setVerified(false);
    h.setVerifyStatus("NONE");
    users.save(h);
    notifier.notifyUser(userId, "আপনার যাচাইকরণ বাতিল করা হয়েছে। প্রয়োজনে নতুন document জমা দিন।");
}

    public void setBlocked(String userId, boolean blocked) {
        User u = users.findById(userId).orElseThrow(() -> new ApiException(404, "User পাওয়া যায়নি"));
        if (u.getRole().equals("ADMIN")) throw new ApiException(400, "Admin ব্লক করা যাবে না");
        u.setBlocked(blocked);
        users.save(u);
    }
}
