package com.blooddonner.service;

import com.blooddonner.model.*;
import com.blooddonner.repo.UserRepository;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Hospital verification: upload a document -> admin approves or rejects. */
@Service
public class HospitalService {
    private final UserRepository users;
    private final FileStorageService files;
    private final Notifier notifier;

    public HospitalService(UserRepository users, FileStorageService files, Notifier notifier) {
        this.users = users; this.files = files; this.notifier = notifier;
    }

    public void submitDocument(User user, MultipartFile document) {
        if (!(user instanceof Hospital h)) throw new ApiException(403, "শুধু হাসপাতালের অ্যাকাউন্ট এটি করতে পারবে");
        if (h.isVerified()) throw new ApiException(409, "আপনার অ্যাকাউন্ট আগেই যাচাই হয়েছে");
        if ("PENDING".equals(h.getVerifyStatus())) throw new ApiException(409, "আপনার document যাচাইয়ের অপেক্ষায় আছে");

        String name = files.save(document);        // checks type (image / PDF) and size (max 5 MB)
        files.delete(h.getLicenseFile());          // remove an older, rejected file
        h.setLicenseFile(name);
        h.setVerifyStatus("PENDING");
        h.setRejectReason(null);
        users.save(h);
        for (User u : users.findAll())
            if (u.getRole().equals("ADMIN"))
                notifier.notifyUser(u.getId(), "হাসপাতাল যাচাইয়ের নতুন document জমা পড়েছে: " + h.getOrgName());
    }

    public List<Map<String, Object>> pending() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (User u : users.findAll()) {
            if (u instanceof Hospital h && "PENDING".equals(h.getVerifyStatus())) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", h.getId()); m.put("orgName", h.getOrgName());
                m.put("username", h.getUsername()); m.put("phone", h.getPhone());
                m.put("file", h.getLicenseFile());
                out.add(m);
            }
        }
        return out;
    }

    private Hospital pendingHospital(String id) {
        User u = users.findById(id).orElseThrow(() -> new ApiException(404, "হাসপাতাল পাওয়া যায়নি"));
        if (!(u instanceof Hospital h)) throw new ApiException(400, "এটি হাসপাতালের অ্যাকাউন্ট নয়");
        if (!"PENDING".equals(h.getVerifyStatus())) throw new ApiException(409, "এটি যাচাইয়ের অপেক্ষায় নেই");
        return h;
    }

    public void approve(String id) {
        Hospital h = pendingHospital(id);
        h.setVerified(true);
        h.setVerifyStatus("APPROVED");
        users.save(h);
        notifier.notifyUser(id, "অভিনন্দন! আপনার হাসপাতাল যাচাই হয়েছে ✔");
    }

    public void reject(String id, String reason) {
        if (reason == null || reason.isBlank()) throw new ApiException(400, "বাতিলের কারণ লিখতে হবে");
        Hospital h = pendingHospital(id);
        h.setVerified(false);
        h.setVerifyStatus("REJECTED");
        h.setRejectReason(reason.trim());
        users.save(h);
        notifier.notifyUser(id, "আপনার হাসপাতাল যাচাই বাতিল হয়েছে। কারণ: " + reason.trim() + "। ঠিক document দিয়ে আবার জমা দিন।");
    }
}