package com.blooddonner.service;

import com.blooddonner.model.*;
import com.blooddonner.repo.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * SOS: the system keeps ACTIVE_SLOTS donors (nearest first) alerted at a time.
 * A donor who declines, or who does not answer within RESPONSE_MINUTES, is replaced by the next nearest donor.
 */
@Service
public class SosService {
    private static final int ACTIVE_SLOTS = 3;          // how many donors are asked at the same time
    private static final double MAX_RADIUS_KM = 20;
    private static final long RESPONSE_MINUTES = 5;
    private static final int RUNNING = 1, EXHAUSTED = 2;

    public record SosResult(int newlyAlerted, int totalAlerted, int waiting, boolean exhausted) {}

    private final ReceiverRepository receivers;
    private final UserRepository users;
    private final ContactRepository contacts;
    private final DonorMatcher matcher;
    private final ContactRequestService contactService;
    private final Notifier notifier;

    public SosService(ReceiverRepository receivers, UserRepository users, ContactRepository contacts,
                      DonorMatcher matcher, ContactRequestService contactService, Notifier notifier) {
        this.receivers = receivers; this.users = users; this.contacts = contacts;
        this.matcher = matcher; this.contactService = contactService; this.notifier = notifier;
    }

    /** The receiver pressed the SOS button. */
    public SosResult broadcast(User owner, String requestId) {
        ReceiverRequest r = receivers.findById(requestId).filter(x -> x.getUserId().equals(owner.getId()))
                .orElseThrow(() -> new ApiException(404, "অনুরোধ পাওয়া যায়নি"));
        if (r.isClosed()) throw new ApiException(409, "এই অনুরোধ সম্পন্ন হয়ে গেছে");
        r.setSosLevel(RUNNING);
        return fill(r, owner, true);
    }

    /** Called right after a donor declined an SOS request: ask the next donor straight away. */
    public void afterDecline(String contactId) {
        ContactRequest c = contacts.findById(contactId).orElse(null);
        if (c == null || !c.isSos() || c.getRequestId() == null) return;
        ReceiverRequest r = receivers.findById(c.getRequestId()).orElse(null);
        if (r == null || r.isClosed() || r.getSosLevel() == 0) return;
        User owner = users.findById(r.getUserId()).orElse(null);
        if (owner != null) fill(r, owner, false);
    }

    /** Every 30 seconds: donors who did not answer in 5 minutes are replaced by the next ones. */
    @Scheduled(fixedDelay = 30_000)
    public void keepAlerting() {
        for (ReceiverRequest r : receivers.findAll()) {
            if (r.isClosed() || r.getSosLevel() != RUNNING) continue;
            User owner = users.findById(r.getUserId()).orElse(null);
            if (owner != null) fill(r, owner, false);
        }
    }

    /** Tops up the "waiting" donors to ACTIVE_SLOTS using the nearest donors not asked yet. */
    private synchronized SosResult fill(ReceiverRequest r, User owner, boolean manual) {
        LocalDateTime freshAfter = LocalDateTime.now().minusMinutes(RESPONSE_MINUTES);
        List<ContactRequest> mine = contacts.findAll().stream()
                .filter(c -> r.getId().equals(c.getRequestId()) && c.isSos()).toList();
        boolean someoneSaidYes = mine.stream()
                .anyMatch(c -> c.getStatus() == Status.ACCEPTED || c.getStatus() == Status.DONATED);
        // a donor still has a "slot" only while the request is pending and younger than 5 minutes
        int waiting = (int) mine.stream()
                .filter(c -> c.getStatus() == Status.PENDING && c.getCreatedAt().isAfter(freshAfter)).count();

        int sent = 0;
        boolean candidatesLeft = false;
        if (manual || !someoneSaidYes) {
            for (DonorMatcher.Candidate c : matcher.eligible(r)) {          // nearest first
                if (c.km() > MAX_RADIUS_KM) break;
                String donorId = c.donor().getId();
                if (r.getNotifiedDonors().contains(donorId)) continue;
                if (waiting + sent >= ACTIVE_SLOTS) { candidatesLeft = true; break; }
                if (contactService.sendSos(owner, c.donor(), r, c.km())) sent++;
                r.getNotifiedDonors().add(donorId);
            }
        }

        boolean exhausted = !candidatesLeft && waiting + sent == 0 && !someoneSaidYes;
        if (sent > 0) r.setSosAt(LocalDateTime.now());
        if (exhausted && r.getSosLevel() == RUNNING) {
            r.setSosLevel(EXHAUSTED);
            if (!manual) notifier.notifyUser(owner.getId(),
                    "২০ কিমির মধ্যে আর নতুন কোনো donor পাওয়া যায়নি। আগে যাঁরা alert পেয়েছেন, তাঁরা এখনও সাড়া দিতে পারেন।");
        }
        receivers.save(r);
        if (!manual && sent > 0) notifier.notifyUser(owner.getId(),
                "SOS: আরও " + sent + " জন donor-কে পাঠানো হয়েছে (মোট " + r.getNotifiedDonors().size() + " জন)।");
        return new SosResult(sent, r.getNotifiedDonors().size(), waiting + sent, exhausted);
    }
}