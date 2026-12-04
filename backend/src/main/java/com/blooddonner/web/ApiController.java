package com.blooddonner.web;

import com.blooddonner.model.*;
import com.blooddonner.service.*;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class ApiController {
    @Autowired private HttpServletRequest request;
    @Autowired private AuthService auth;
    @Autowired private ProfileService profiles;
    @Autowired private DonorMatcher matcher;
    @Autowired private NotificationService notifications;
    @Autowired private ContactRequestService contacts;
    @Autowired private VerificationService verification;
    @Autowired private FileStorageService files;
    @Autowired private AiService ai;
    @Autowired private GeoService geo;
    @Autowired private AccountService accounts;
    @Autowired private SosService sos;
    @Autowired private StockService stock;
    @Autowired private HospitalService hospitals;
    @Autowired private DonorDashboardService dashboard;

    private String token() { return request.getHeader("X-Token"); }
    private User me() { return auth.userFromToken(token()); }
    private User admin() {
        User u = me();
        if (!u.getRole().equals("ADMIN")) throw new ApiException(403, "শুধু admin এই কাজ করতে পারবেন");
        return u;
    }
    private User member() {
        User u = me();
        if (u.getRole().equals("ADMIN")) throw new ApiException(403, "Admin এই কাজ করতে পারবেন না");
        return u;
    }

    private User donorMember() {
        User u = member();
        if (!Member.DONOR.equals(u.getAccountType())) throw new ApiException(403, "এই অ্যাকাউন্ট রক্তদাতার নয়");
        return u;
    }
    private User receiverMember() {
        User u = member();
        if (!Member.RECEIVER.equals(u.getAccountType()) && !Hospital.TYPE.equals(u.getAccountType()))
            throw new ApiException(403, "এই অ্যাকাউন্ট রক্তগ্রহীতা বা হাসপাতালের নয়");
        return u;
    }

    // ---------- public ----------
    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("canDonateTo", BloodRules.CAN_DONATE_TO, "gapDays", matcher.getGapDays(),
                "groups", BloodRules.GROUPS, "minAge", BloodRules.MIN_AGE, "maxAge", BloodRules.MAX_AGE);
    }

    // ---------- AI chatbot (public: the info page is open to guests) ----------
    @PostMapping("/ai/chat")
    public Map<String, Object> chat(@RequestBody Map<String, List<Map<String, String>>> b) {
        return Map.of("reply", ai.chat(request.getRemoteAddr(), b.getOrDefault("messages", List.of())));
    }
    @PostMapping("/ai/parse-request")
    public Map<String, Object> parseRequest(@RequestBody Map<String, String> b) {
        receiverMember();
        return ai.parseRequest(request.getRemoteAddr(), b.get("text"));
    }
    @GetMapping("/eligibility")
public List<EligibilityRules.Question> eligibility() { return EligibilityRules.QUESTIONS; }
    @GetMapping("/ai/status")
    public Map<String, Object> aiStatus() { return Map.of("enabled", ai.enabled()); }

    // ---------- Location API: GPS -> area name ----------
    @GetMapping("/geo/reverse")
    public Map<String, Object> reverse(@RequestParam double lat, @RequestParam double lng) {
        me();
        return Map.of("area", geo.areaName(lat, lng));
    }
    @GetMapping("/stock")
public List<Map<String, Object>> stockBoard() { me(); return stock.board(); }

@GetMapping("/hospital/stock")
public Map<String, Object> myStock() { return stock.mine(me()); }

@PostMapping("/hospital/stock")
public Map<String, Object> saveStock(@RequestBody Map<String, Integer> body) { return stock.update(me(), body); }

@PostMapping("/hospital/location")
public Map<String, Object> hospitalLocation(@RequestBody Map<String, Object> b) {
    Double lat = b.get("lat") instanceof Number n ? n.doubleValue() : null;
    Double lng = b.get("lng") instanceof Number n2 ? n2.doubleValue() : null;
    stock.setLocation(me(), lat, lng, b.get("area") == null ? null : b.get("area").toString());
    return Map.of("ok", true);
}

    // ---------- auth ----------
    // "demoOtp" is returned only because real SMS is not connected (demo mode).
    @PostMapping("/auth/signup")
    public Map<String, Object> signup(@RequestBody Map<String, String> b) {
        return Map.of("demoOtp", auth.startSignup(b.get("username"), b.get("phone"), b.get("password"), b.get("type"), b.get("orgName")));
    }
    @PostMapping("/auth/signup/verify")
    public Map<String, Object> verifySignup(@RequestBody Map<String, String> b) {
        return auth.finishSignup(b.get("phone"), b.get("otp"));
    }
    @PostMapping("/auth/signup/resend")
public Map<String, Object> resendSignup(@RequestBody Map<String, String> b) {
    return Map.of("demoOtp", auth.resendSignupOtp(b.get("phone")));
}
    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, String> b) {
       return auth.login(b.get("username"), b.get("password"), b.get("type"));
    }
    @PostMapping("/auth/forgot/otp")
    public Map<String, Object> forgotOtp(@RequestBody Map<String, String> b) {
        return Map.of("demoOtp", auth.startRecovery(b.get("phone")));
    }
    @PostMapping("/auth/forgot/username")
    public Map<String, Object> forgotUsername(@RequestBody Map<String, String> b) {
        return Map.of("username", auth.recoverUsername(b.get("phone"), b.get("otp")));
    }
    @PostMapping("/auth/forgot/password")
    public Map<String, Object> forgotPassword(@RequestBody Map<String, String> b) {
        auth.resetPassword(b.get("phone"), b.get("username"), b.get("otp"), b.get("newPassword"));
        return Map.of("ok", true);
    }
    @PostMapping(value = "/hospital/document", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public Map<String, Object> hospitalDocument(@RequestParam(required = false) MultipartFile document) {
    hospitals.submitDocument(member(), document);
    return Map.of("ok", true);
}
@GetMapping("/admin/hospitals/pending")
public List<Map<String, Object>> pendingHospitals() { admin(); return hospitals.pending(); }

@PostMapping("/admin/hospitals/{id}/approve")
public Map<String, Object> approveHospital(@PathVariable String id) { admin(); hospitals.approve(id); return Map.of("ok", true); }

@PostMapping("/admin/hospitals/{id}/reject")
public Map<String, Object> rejectHospital(@PathVariable String id, @RequestBody Map<String, String> b) {
    admin();
    hospitals.reject(id, b.get("reason"));
    return Map.of("ok", true);
}
    @PostMapping("/auth/logout")
    public Map<String, Object> logout() { auth.logout(token()); return Map.of("ok", true); }
    @GetMapping("/me")
    public Map<String, Object> meView() { return auth.view(me()); }
    @DeleteMapping("/me")
    public Map<String, Object> deleteMe(@RequestBody Map<String, String> b) {
        accounts.delete(member(), b.get("password"));
        return Map.of("ok", true);
    }

    // ---------- donor ----------
    @PostMapping(value = "/donor", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public DonorProfile submitDonor(@RequestParam Map<String, String> params,       // <-- new
                                @RequestParam String name, @RequestParam int age, @RequestParam String bloodGroup,
                                @RequestParam String address, @RequestParam String area,
                                @RequestParam(required = false) Double lat, @RequestParam(required = false) Double lng,
                                @RequestParam(required = false) String division,
                                @RequestParam(required = false) String lastDonation,
                                @RequestParam MultipartFile nid, @RequestParam MultipartFile medical) {
    User u = donorMember();                                                    // <-- new
    EligibilityRules.validate(params);                                         // <-- new
    return profiles.submitDonor(u, name, age, bloodGroup, address, area, lat, lng, division, lastDonation, nid, medical);
}
    @GetMapping("/donor/mine")
    public Object myDonor() {
        return profiles.donorOf(donorMember().getId()).<Object>map(d -> d).orElse(Map.of());
    }
    @PostMapping("/donor/availability")
    public Map<String, Object> availability(@RequestBody Map<String, Boolean> b) {
        profiles.setAvailability(donorMember(), Boolean.TRUE.equals(b.get("available")));
        return Map.of("ok", true);
    }
    @GetMapping("/donor/profile")
    public Map<String, Object> donorProfile() { return dashboard.profile(donorMember()); }

    @GetMapping("/donor/history")
    public Map<String, Object> donorHistory(@RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "5") int size) {
    return dashboard.history(donorMember(), page, Math.min(Math.max(size, 1), 20));
}

    // ---------- receiver ----------
    @PostMapping(value = "/receiver", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
public ReceiverRequest submitRequest(@RequestParam Map<String, String> params,
                                     @RequestParam(required = false) MultipartFile medical) {
    return profiles.submitRequest(receiverMember(), new HashMap<String, Object>(params), medical);
}
    @GetMapping("/receiver/{id}/matches")
    public DonorMatcher.MatchResult matches(@PathVariable String id) {
        User u = receiverMember();
        return matcher.match(profiles.request(id, u.getId()));
    }

    @PostMapping("/receiver/{id}/sos")
    public SosService.SosResult sendSos(@PathVariable String id) { return sos.broadcast(receiverMember(), id); }

    // ---------- contact requests ----------
    @PostMapping("/contact")
    public Map<String, Object> sendContact(@RequestBody Map<String, String> b) {
        User u = receiverMember();
        contacts.send(u, b.get("donorId"), profiles.request(b.get("requestId"), u.getId()));
        return Map.of("ok", true);
    }
    @GetMapping("/contact/incoming")
    public List<Map<String, Object>> incoming() { return contacts.incoming(donorMember()); }
    @GetMapping("/contact/outgoing")
    public List<Map<String, Object>> outgoing() { return contacts.outgoing(receiverMember()); }
    @PostMapping("/contact/{id}/received")
    public Map<String, Object> received(@PathVariable String id) {
        contacts.markReceived(receiverMember(), id);
        return Map.of("ok", true);
    }
    @GetMapping("/contact/{id}/report")
public ResponseEntity<FileSystemResource> contactReport(@PathVariable String id) throws Exception {
    Path p = files.path(contacts.reportFileFor(me(), id));
    if (!Files.exists(p)) throw new ApiException(404, "ফাইল পাওয়া যায়নি");
    String type = Files.probeContentType(p);
    return ResponseEntity.ok().contentType(MediaType.parseMediaType(type == null ? "application/octet-stream" : type))
            .body(new FileSystemResource(p));
}
    @PostMapping("/contact/{id}/respond")
    public Map<String, Object> respond(@PathVariable String id, @RequestBody Map<String, Boolean> b) {
        contacts.respond(donorMember(), id, Boolean.TRUE.equals(b.get("accept")));
        return Map.of("ok", true);
    }

    // ---------- notifications ----------
    @GetMapping("/notifications")
    public List<Notification> myNotifications() { return notifications.forUser(me().getId()); }
    @PostMapping("/notifications/read")
    public Map<String, Object> readAll() { notifications.markAllRead(me().getId()); return Map.of("ok", true); }

    // ---------- admin ----------
    @GetMapping("/admin/stats")
    public Map<String, Long> stats() { admin(); return verification.stats(); }
    @GetMapping("/admin/donors")
    public List<DonorProfile> donorsByStatus(@RequestParam(defaultValue = "PENDING") Status status) {
        admin();
        return verification.byStatus(status);
    }
    @PostMapping("/admin/donors/{id}/approve")
    public Map<String, Object> approve(@PathVariable String id) { admin(); verification.approve(id); return Map.of("ok", true); }
    @PostMapping("/admin/donors/{id}/reject")
    public Map<String, Object> reject(@PathVariable String id, @RequestBody Map<String, String> b) {
        admin();
        verification.reject(id, b.get("reason"));
        return Map.of("ok", true);
    }
    @GetMapping("/admin/users")
    public List<Map<String, Object>> users() { admin(); return verification.userList(); }
    @PostMapping("/admin/users/{id}/verification-reminder")
public Map<String, Object> sendVerificationReminder(@PathVariable String id) {
    admin();
    verification.sendVerificationReminder(id);
    return Map.of("ok", true);
}
    @PostMapping("/admin/users/{id}/block")
    public Map<String, Object> block(@PathVariable String id, @RequestBody Map<String, Boolean> b) {
        admin();
        verification.setBlocked(id, Boolean.TRUE.equals(b.get("blocked")));
        return Map.of("ok", true);
    }
    @PostMapping("/admin/users/{id}/verify")
    public Map<String, Object> verifyHospital(@PathVariable String id, @RequestBody Map<String, Boolean> b) {
        admin();
        verification.setHospitalVerified(id, Boolean.TRUE.equals(b.get("verified")));
        return Map.of("ok", true);
    }
    @GetMapping("/admin/files/{name}")
    public ResponseEntity<FileSystemResource> file(@PathVariable String name) throws Exception {
        admin();
        Path p = files.path(name);
        if (!Files.exists(p)) throw new ApiException(404, "ফাইল পাওয়া যায়নি");
        String type = Files.probeContentType(p);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(type == null ? "application/octet-stream" : type))
                .body(new FileSystemResource(p));
    }
}
