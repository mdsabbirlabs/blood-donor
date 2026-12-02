package com.blooddonner.service;

import com.blooddonner.model.*;
import com.blooddonner.repo.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Service;

/** The phone number is shown only after the donor accepts. */
@Service
public class ContactRequestService {
    private final ContactRepository contacts;
    private final DonorRepository donors;
    private final ReceiverRepository receivers;
    private final Notifier notifier;

    public ContactRequestService(ContactRepository contacts, DonorRepository donors,
                                 ReceiverRepository receivers, Notifier notifier) {
        this.contacts = contacts; this.donors = donors; this.receivers = receivers; this.notifier = notifier;
    }
    /** All contact requests, newest first. */
private List<ContactRequest> newestFirst() {
    List<ContactRequest> list = new ArrayList<>(contacts.findAll());
    list.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
    return list;
}

private static String time(ContactRequest c) {
    return c.getCreatedAt().toString().replace('T', ' ').substring(0, 16);   // 2026-12-01 13:37
}

    /** Normal request: the receiver picked one donor from the list. */
    public ContactRequest send(User receiver, String donorProfileId, ReceiverRequest rr) {
        DonorProfile d = donors.findById(donorProfileId).filter(x -> x.getStatus() == Status.APPROVED)
                .orElseThrow(() -> new ApiException(404, "Donor পাওয়া যায়নি"));
        if (d.getUserId().equals(receiver.getId())) throw new ApiException(400, "নিজেকে অনুরোধ পাঠানো যাবে না");
        if (rr.isClosed()) throw new ApiException(409, "এই অনুরোধ সম্পন্ন হয়ে গেছে");
        boolean exists = contacts.findAll().stream().anyMatch(c -> c.getReceiverUserId().equals(receiver.getId())
                && c.getDonorProfileId().equals(donorProfileId) && c.getStatus() != Status.DECLINED);
        if (exists) throw new ApiException(409, "আপনি আগেই অনুরোধ পাঠিয়েছেন");
        return create(receiver, d, rr, false,
                displayName(receiver) + " আপনার সাথে যোগাযোগ করতে চান। Inbox থেকে গ্রহণ বা বাতিল করুন।");
    }

    /** SOS request, created automatically for every donor in the radius. false = donor already had one. */
    public boolean sendSos(User receiver, DonorProfile d, ReceiverRequest rr, double km) {
        boolean exists = contacts.findAll().stream().anyMatch(c -> rr.getId().equals(c.getRequestId())
                && c.getDonorProfileId().equals(d.getId()));
        if (exists) return false;
        double rounded = Math.round(km * 10) / 10.0;
        create(receiver, d, rr, true, "🚨 SOS: " + rr.getBloodGroup() + " রক্ত জরুরি দরকার! " + rr.getHospital()
                + " (" + rr.getArea() + "), প্রায় " + rounded + " কিমি দূরে। Inbox থেকে দ্রুত সাড়া দিন।");
        return true;
    }

    private ContactRequest create(User receiver, DonorProfile d, ReceiverRequest rr, boolean sos, String message) {
        ContactRequest c = new ContactRequest();
        c.setReceiverUserId(receiver.getId()); c.setReceiverName(displayName(receiver));
        c.setDonorProfileId(d.getId()); c.setDonorUserId(d.getUserId());
        c.setRequestId(rr.getId()); c.setSos(sos); c.setVerifiedHospital(rr.isVerifiedHospital());
        c.setHospital(rr.getHospital()); c.setNeededDate(rr.getNeededDate());
        c.setUrgency(rr.getAiUrgency()); c.setSpamRisk(rr.getAiSpamRisk());
        contacts.save(c);
        notifier.notifyUser(d.getUserId(), message);
        return c;
    }

    private String displayName(User u) {
        return u instanceof Hospital h && h.getOrgName() != null ? h.getOrgName() : u.getUsername();
    }

    public void respond(User donor, String requestId, boolean accept) {
        ContactRequest c = contacts.findById(requestId).filter(x -> x.getDonorUserId().equals(donor.getId()))
                .orElseThrow(() -> new ApiException(404, "অনুরোধ পাওয়া যায়নি"));
        if (c.getStatus() != Status.PENDING) throw new ApiException(409, "আগেই উত্তর দেওয়া হয়েছে");
        c.setStatus(accept ? Status.ACCEPTED : Status.DECLINED);
        contacts.save(c);
        notifier.notifyUser(c.getReceiverUserId(), accept
                ? "Donor আপনার অনুরোধ গ্রহণ করেছেন। Inbox-এ ফোন নম্বর দেখুন।"
                : "Donor এই মুহূর্তে যোগাযোগ করতে পারছেন না। অন্য donor চেষ্টা করুন।");
    }

    /** Receiver says "I got the blood": donor's last donation date is updated, so the cooldown starts by itself. */
    public void markReceived(User receiver, String contactId) {
        ContactRequest c = contacts.findById(contactId).filter(x -> x.getReceiverUserId().equals(receiver.getId()))
                .orElseThrow(() -> new ApiException(404, "অনুরোধ পাওয়া যায়নি"));
        if (c.getStatus() != Status.ACCEPTED)
            throw new ApiException(409, "Donor অনুরোধ গ্রহণ করার পরেই এটি নিশ্চিত করা যাবে");
        c.setStatus(Status.DONATED);
        c.setDonatedAt(LocalDateTime.now());
        contacts.save(c);

        donors.findById(c.getDonorProfileId()).ifPresent(d -> {
            d.setLastDonation(LocalDateTime.now());
            d.setDonationCount(d.getDonationCount() + 1);
            donors.save(d);
            notifier.notifyUser(d.getUserId(), "ধন্যবাদ! আপনার রক্তদান নিশ্চিত হয়েছে। শেষ রক্তদানের তারিখ আপডেট হয়েছে, কিছুদিন বিশ্রাম নিন।");
        });
        if (c.getRequestId() != null)
            receivers.findById(c.getRequestId()).ifPresent(r -> { r.setClosed(true); receivers.save(r); });
    }

    /** Who may open the medical report: the donor who got the request, the receiver, or the admin. */
    public String reportFileFor(User viewer, String contactId) {
        ContactRequest c = contacts.findById(contactId)
                .orElseThrow(() -> new ApiException(404, "অনুরোধ পাওয়া যায়নি"));
        boolean allowed = viewer.getRole().equals("ADMIN")
                || c.getDonorUserId().equals(viewer.getId()) || c.getReceiverUserId().equals(viewer.getId());
        if (!allowed) throw new ApiException(403, "এই report দেখার অনুমতি নেই");
        String file = receivers.findById(c.getRequestId()).map(ReceiverRequest::getMedicalFile).orElse(null);
        if (file == null) throw new ApiException(404, "এই অনুরোধে কোনো report নেই");
        return file;
    }

    public List<Map<String, Object>> incoming(User donor) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (ContactRequest c : newestFirst()) {
            if (!c.getDonorUserId().equals(donor.getId())) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId()); m.put("from", c.getReceiverName()); m.put("status", c.getStatus().name());
            m.put("time", time(c));
            m.put("hospital", c.getHospital()); m.put("neededDate", c.getNeededDate());
            m.put("urgency", c.getUrgency()); m.put("spamRisk", c.getSpamRisk());
            m.put("sos", c.isSos()); m.put("verifiedHospital", c.isVerifiedHospital());
            m.put("hasReport", c.getRequestId() != null
                    && receivers.findById(c.getRequestId()).map(r -> r.getMedicalFile() != null).orElse(false));
            out.add(m);
        }
       
        return out;
    }

    /** Phone is included ONLY while status is ACCEPTED. */
    public List<Map<String, Object>> outgoing(User receiver) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (ContactRequest c : newestFirst()) {
            if (!c.getReceiverUserId().equals(receiver.getId())) continue;
            DonorProfile d = donors.findById(c.getDonorProfileId()).orElse(null);
            if (d == null) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId()); m.put("donorName", d.getName()); m.put("bloodGroup", d.getBloodGroup());
            m.put("status", c.getStatus().name()); m.put("sos", c.isSos());

            m.put("time", time(c));
            m.put("phone", c.getStatus() == Status.ACCEPTED ? d.getPhone() : null);
            out.add(m);
        }
        return out;
    }
}