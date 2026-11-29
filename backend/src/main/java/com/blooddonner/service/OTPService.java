package com.blooddonner.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class OTPService {
    private static final int VALID_MINUTES = 2, MAX_ATTEMPTS = 3;

    private static class Entry { String code; Instant expires; int attempts; }

    private final Map<String, Entry> store = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final OTPSender sender;

    public OTPService(OTPSender sender) { this.sender = sender; }

    public String generate(String phone) {
        Entry e = new Entry();
        e.code = String.format("%06d", random.nextInt(1_000_000));
        e.expires = Instant.now().plusSeconds(VALID_MINUTES * 60L);
        store.put(phone, e);
        sender.send(phone, e.code);
        return e.code;
    }

    /** Throws if wrong or expired. A correct code is used up. */
    public void verify(String phone, String code) {
        Entry e = store.get(phone);
        if (e == null) throw new ApiException(400, "আগে OTP পাঠান");
        if (Instant.now().isAfter(e.expires)) {
            store.remove(phone);
            throw new ApiException(400, "OTP-এর মেয়াদ শেষ, নতুন OTP নিন");
        }
        if (!e.code.equals(code)) {
            if (++e.attempts >= MAX_ATTEMPTS) {
                store.remove(phone);
                throw new ApiException(400, "৩ বার ভুল হয়েছে, নতুন OTP নিন");
            }
            throw new ApiException(400, "OTP ভুল হয়েছে");
        }
        store.remove(phone);
    }
}
