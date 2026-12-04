package com.blooddonner.service;

import com.blooddonner.model.*;
import com.blooddonner.repo.UserRepository;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

@Service
public class AuthService {
    private final UserRepository users;
    private final OTPService otp;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final Map<String, String> sessions = new ConcurrentHashMap<>();       // token -> userId
    private final Map<String, String[]> pending = new ConcurrentHashMap<>();     // phone -> {username, hash}

    public AuthService(UserRepository users, OTPService otp,
                   @Value("${admin.password:admin12345}") String adminPassword) {
        this.users = users;
        this.otp = otp;
        if (byUsername("admin").isEmpty())   // fixed demo admin
           users.save(new Admin("admin", "01000000000", encoder.encode(adminPassword)));
    }

    private Optional<User> byUsername(String u) {
        return users.findAll().stream().filter(x -> x.getUsername().equalsIgnoreCase(u)).findFirst();
    }
    private List<User> allByPhone(String p) {
    return users.findAll().stream().filter(x -> x.getPhone().equals(p)).toList();
}
private String typeLabel(String type) {
    return switch (type) { case "DONOR" -> "রক্তদাতা"; case "RECEIVER" -> "রক্তগ্রহীতা"; case "HOSPITAL" -> "হাসপাতালের"; case "ADMIN" -> "Admin"; default -> type; };
}
    private void checkPhone(String phone) {
        if (phone == null || !phone.matches("01\\d{9}"))
            throw new ApiException(400, "ফোন নম্বর ১১ digit এর হতে হবে এবং 01 দিয়ে শুরু হতে হবে");
    }

    // ----- signup -----
    public synchronized String startSignup(String username, String phone, String password, String type, String orgName) {
        if (!Member.DONOR.equals(type) && !Member.RECEIVER.equals(type) && !Hospital.TYPE.equals(type))
            throw new ApiException(400, "আগে আপনি কে — রক্তদাতা, রক্তগ্রহীতা না হাসপাতাল — তা বেছে নিন");
        if (Hospital.TYPE.equals(type) && (orgName == null || orgName.trim().length() < 3))
            throw new ApiException(400, "হাসপাতাল / ব্লাড ব্যাংকের নাম দিন");
        if (username == null || !username.matches("[A-Za-z0-9_]{3,20}"))
            throw new ApiException(400, "Username ৩-২০ অক্ষরের (ইংরেজি অক্ষর, সংখ্যা বা _) হতে হবে");
        checkPhone(phone);
        if (password == null || password.length() < 8) throw new ApiException(400, "Password কমপক্ষে ৮ অক্ষরের হতে হবে");
        if (byUsername(username).isPresent()) throw new ApiException(409, "এই username আগেই নেওয়া হয়েছে");
        // One phone number can belong to only one account across all account types.
        if (!allByPhone(phone).isEmpty() || pending.containsKey(phone))
            throw new ApiException(409, "এই মোবাইল নম্বর দিয়ে ইতিমধ্যে একটি অ্যাকাউন্ট তৈরি করা হয়েছে।");

        pending.put(phone, new String[]{username, encoder.encode(password), type, orgName == null ? "" : orgName.trim()});
        return otp.generate(phone);
    }

    public synchronized Map<String, Object> finishSignup(String phone, String code) {
        otp.verify(phone, code);
        String[] p = pending.remove(phone);
        if (p == null) throw new ApiException(400, "আবার signup করুন");

        // Re-check after OTP verification so a phone cannot be registered twice.
        if (!allByPhone(phone).isEmpty())
            throw new ApiException(409, "এই মোবাইল নম্বর দিয়ে ইতিমধ্যে একটি অ্যাকাউন্ট তৈরি করা হয়েছে।");

        User u = Hospital.TYPE.equals(p[2]) ? new Hospital(p[0], phone, p[1], p[3]) : new Member(p[0], phone, p[1], p[2]);
        return session(users.save(u));
    }

    // ----- login -----
    public Map<String, Object> login(String username, String password, String type) {
    User u = byUsername(username == null ? "" : username)
            .filter(x -> encoder.matches(password == null ? "" : password, x.getPasswordHash()))
            .orElseThrow(() -> new ApiException(401, "Username বা password ভুল"));
    if (u.isBlocked()) throw new ApiException(403, "আপনার অ্যাকাউন্ট ব্লক করা হয়েছে");
    // each login page accepts only its own kind of account
    if (type != null && !type.isBlank() && !type.equals(u.getAccountType()))
        throw new ApiException(403, "এই অ্যাকাউন্টটি " + typeLabel(u.getAccountType())
                + " অ্যাকাউন্ট। সঠিক পাতা থেকে login করুন।");
    return session(u);
}

    // ----- forgot username / password -----
    public String startRecovery(String phone) {
        checkPhone(phone);
        if (allByPhone(phone).isEmpty())
            throw new ApiException(404, "এই নম্বরে কোনো অ্যাকাউন্ট নেই। নতুন অ্যাকাউন্ট খুলুন।");
        return otp.generate(phone);
    }
    public String recoverUsername(String phone, String code) {
    otp.verify(phone, code);
    List<User> list = allByPhone(phone);
    if (list.isEmpty()) throw new ApiException(404, "অ্যাকাউন্ট পাওয়া যায়নি");
    return String.join(", ", list.stream().map(u -> typeLabel(u.getAccountType()) + ": " + u.getUsername()).toList());
}
    public void resetPassword(String phone, String username, String code, String newPassword) {
    if (newPassword == null || newPassword.length() < 8) throw new ApiException(400, "Password কমপক্ষে ৮ অক্ষরের হতে হবে");
    otp.verify(phone, code);
    User u = byUsername(username == null ? "" : username).filter(x -> x.getPhone().equals(phone))
            .orElseThrow(() -> new ApiException(404, "এই নম্বরের সাথে এই username-এর অ্যাকাউন্ট মেলেনি। আবার OTP নিন।"));
    u.setPasswordHash(encoder.encode(newPassword));
    users.save(u);
}

    // ----- sessions -----
    private Map<String, Object> session(User u) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, u.getId());
        return Map.of("token", token, "user", view(u));
    }
    public Map<String, Object> view(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId()); m.put("username", u.getUsername()); m.put("phone", u.getPhone());
        m.put("role", u.getRole()); m.put("accountType", u.getAccountType()); m.put("dashboard", u.getDashboard());
        if (u instanceof Hospital h) {
    m.put("orgName", h.getOrgName()); m.put("verified", h.isVerified());
    m.put("verifyStatus", h.getVerifyStatus()); m.put("rejectReason", h.getRejectReason());
}
        return m;
    }
    public User userFromToken(String token) {
        String id = token == null ? null : sessions.get(token);
        User u = id == null ? null : users.findById(id).orElse(null);
        if (u == null) throw new ApiException(401, "আগে login করুন");
        if (u.isBlocked()) throw new ApiException(403, "আপনার অ্যাকাউন্ট ব্লক করা হয়েছে");
        return u;
    }
    public void logout(String token) { sessions.remove(token); }

    public void requirePassword(User u, String password) {
        if (password == null || !encoder.matches(password, u.getPasswordHash())) throw new ApiException(401, "Password ভুল হয়েছে");
    }
    public void dropSessions(String userId) { sessions.values().removeIf(id -> id.equals(userId)); }

    /** New OTP for a signup that is waiting for verification (used when the old one expired). */
public String resendSignupOtp(String phone) {
    if (phone == null || !pending.containsKey(phone)) throw new ApiException(400, "আবার signup করুন");
    return otp.generate(phone);
}
}
