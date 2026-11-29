package com.blooddonner.service;

import com.blooddonner.model.*;
import com.blooddonner.repo.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Donor profile form and receiver request form. */
@Service
public class ProfileService {
    private final DonorRepository donors;
    private final ReceiverRepository receivers;
    private final LocationService location;
    private final FileStorageService files;
    private final NotificationService notifications;
    private final UserRepository users;
    private final AiService ai;

    public ProfileService(DonorRepository donors, ReceiverRepository receivers, LocationService location,
                          FileStorageService files, NotificationService notifications, UserRepository users, AiService ai) {
        this.donors = donors; this.receivers = receivers; this.location = location;
        this.files = files; this.notifications = notifications; this.users = users; this.ai = ai;
    }

    private void requireGroup(String g) {
        if (!BloodRules.GROUPS.contains(g)) throw new ApiException(400, "সঠিক রক্তের গ্রুপ নির্বাচন করুন");
    }
    private void requireText(String v, String label) {
        if (v == null || v.isBlank()) throw new ApiException(400, label + " দিতে হবে");
    }

    public Optional<DonorProfile> donorOf(String userId) {
        return donors.findAll().stream().filter(d -> d.getUserId().equals(userId)).findFirst();
    }

    public DonorProfile submitDonor(User user, String name, int age, String bloodGroup, String address, String area,
                                    Double lat, Double lng, String division, String lastDonation,
                                    MultipartFile nid, MultipartFile medical) {
        requireText(name, "নাম"); requireText(address, "ঠিকানা"); requireText(area, "এলাকা"); requireGroup(bloodGroup);
        if (age < BloodRules.MIN_AGE || age > BloodRules.MAX_AGE)
            throw new ApiException(400, "রক্তদাতার বয়স " + BloodRules.MIN_AGE + " থেকে " + BloodRules.MAX_AGE + " এর মধ্যে হতে হবে");
        Optional<DonorProfile> old = donorOf(user.getId());
        if (old.isPresent() && old.get().getStatus() != Status.REJECTED)
            throw new ApiException(409, "আপনার donor profile আগেই জমা দেওয়া আছে");

        double[] pos = location.resolveArea(lat, lng, area);
        DonorProfile d = old.orElseGet(DonorProfile::new);   // rejected donor submits again -> reuse
        d.setUserId(user.getId()); d.setName(name.trim()); d.setAge(age); d.setPhone(user.getPhone());
        d.setBloodGroup(bloodGroup); d.setAddress(address.trim()); d.setArea(area.trim());
        d.setLat(pos[0]); d.setLng(pos[1]);
        d.setNidFile(files.save(nid)); d.setMedicalFile(files.save(medical));
        d.setLastDonation(parseDateTime(lastDonation));
        d.setStatus(Status.PENDING); d.setRejectReason(null); d.setAvailable(true);
        donors.save(d);
        users.findAll().stream().filter(u -> u.getRole().equals("ADMIN"))
                .forEach(a -> notifications.notifyUser(a.getId(), "নতুন donor profile যাচাইয়ের অপেক্ষায়: " + d.getName()));
        return d;
    }

    private LocalDateTime parseDateTime(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            LocalDateTime t = s.length() <= 10 ? LocalDate.parse(s).atStartOfDay() : LocalDateTime.parse(s);
            if (t.isAfter(LocalDateTime.now())) throw new ApiException(400, "শেষ রক্তদানের তারিখ ভবিষ্যতের হতে পারবে না");
            return t;
        } catch (java.time.format.DateTimeParseException e) { throw new ApiException(400, "তারিখ ঠিক নয়"); }
    }

    public void setAvailability(User user, boolean available) {
        DonorProfile d = donorOf(user.getId()).orElseThrow(() -> new ApiException(404, "Donor profile নেই"));
        d.setAvailable(available);
        donors.save(d);
    }

    public ReceiverRequest submitRequest(User user, Map<String, Object> b, MultipartFile medical) {
    if (medical == null || medical.isEmpty()) throw new ApiException(400, "রোগীর medical report দিতে হবে");
        ReceiverRequest r = new ReceiverRequest();
        r.setUserId(user.getId()); r.setPhone(user.getPhone());
        r.setName(str(b, "name")); r.setBloodGroup(str(b, "bloodGroup")); r.setHospital(str(b, "hospital"));
        r.setArea(str(b, "area")); r.setReason(str(b, "reason")); r.setNeededDate(str(b, "neededDate"));
        requireText(r.getName(), "নাম"); requireText(r.getHospital(), "হাসপাতালের নাম"); requireText(r.getArea(), "এলাকা");
        requireText(r.getReason(), "কারণ"); requireText(r.getNeededDate(), "কবে রক্ত লাগবে");
        requireGroup(r.getBloodGroup());
        try { r.setAge(Integer.parseInt(str(b, "age"))); } catch (NumberFormatException e) { throw new ApiException(400, "বয়স সংখ্যায় দিন"); }
        if (r.getAge() < 0 || r.getAge() > 120) throw new ApiException(400, "বয়স ঠিক নয়");
        double[] pos = location.resolveArea(num(b, "lat"), num(b, "lng"), r.getArea());
        r.setLat(pos[0]); r.setLng(pos[1]);
        r.setVerifiedHospital(user instanceof Hospital h && h.isVerified());
        AiService.Assessment a = ai.assess(r.getBloodGroup(), r.getHospital(), r.getNeededDate(), r.getReason());
        if (a != null) { r.setAiUrgency(a.urgency()); r.setAiSpamRisk(a.spamRisk()); r.setAiNote(a.note()); }
        r.setMedicalFile(files.save(medical));   // file type and size (max 5 MB) are checked inside
return receivers.save(r);
        
    }

    public ReceiverRequest request(String id, String userId) {
        return receivers.findById(id).filter(r -> r.getUserId().equals(userId))
                .orElseThrow(() -> new ApiException(404, "অনুরোধ পাওয়া যায়নি"));
    }

    private static String str(Map<String, Object> m, String k) { Object v = m.get(k); return v == null ? null : v.toString().trim(); }
    private static Double num(Map<String, Object> m, String k) {
    Object v = m.get(k);
    if (v instanceof Number n) return n.doubleValue();
    if (v instanceof String s && !s.isBlank()) {
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return null; }
    }
    return null;
}
}
