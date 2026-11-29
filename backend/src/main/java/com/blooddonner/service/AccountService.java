package com.blooddonner.service;

import com.blooddonner.model.*;
import com.blooddonner.repo.*;
import org.springframework.stereotype.Service;

/** Deletes an account together with everything that belongs to it. */
@Service
public class AccountService {
    private final UserRepository users;
    private final DonorRepository donors;
    private final ReceiverRepository receivers;
    private final NotificationRepository notifications;
    private final ContactRepository contacts;
    private final FileStorageService files;
    private final AuthService auth;

    public AccountService(UserRepository users, DonorRepository donors, ReceiverRepository receivers,
                          NotificationRepository notifications, ContactRepository contacts,
                          FileStorageService files, AuthService auth) {
        this.users = users; this.donors = donors; this.receivers = receivers;
        this.notifications = notifications; this.contacts = contacts; this.files = files; this.auth = auth;
    }

    public void delete(User user, String password) {
        if (user.getRole().equals("ADMIN")) throw new ApiException(400, "Admin অ্যাকাউন্ট মোছা যাবে না");
        auth.requirePassword(user, password);          // must type the password again
        String id = user.getId();

        for (DonorProfile d : donors.findAll()) if (d.getUserId().equals(id)) {
            files.delete(d.getNidFile());               // also remove the uploaded NID / medical files
            files.delete(d.getMedicalFile());
            donors.delete(d.getId());
        }
        for (ReceiverRequest r : receivers.findAll()) if (r.getUserId().equals(id)) {
    files.delete(r.getMedicalFile());
    receivers.delete(r.getId());
}
        for (ContactRequest c : contacts.findAll())
            if (c.getReceiverUserId().equals(id) || c.getDonorUserId().equals(id)) contacts.delete(c.getId());
        for (Notification n : notifications.findAll()) if (n.getUserId().equals(id)) notifications.delete(n.getId());
        if (user instanceof Hospital h) files.delete(h.getLicenseFile());
        users.delete(id);
        auth.dropSessions(id);
    }
}
