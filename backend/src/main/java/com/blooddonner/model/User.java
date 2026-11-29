package com.blooddonner.model;

import com.fasterxml.jackson.annotation.*;
import java.util.UUID;

/** ABSTRACTION: common data for every account. INHERITANCE: Member and Admin extend it. */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
@JsonSubTypes({
    @JsonSubTypes.Type(value = Member.class, name = "member"),
    @JsonSubTypes.Type(value = Admin.class, name = "admin"),
    @JsonSubTypes.Type(value = Hospital.class, name = "hospital")
})
public abstract class User implements HasId {
    private String id = UUID.randomUUID().toString();
    private String username;
    private String phone;
    private String passwordHash;   // ENCAPSULATION: private, BCrypt hash only
    private boolean blocked;

    protected User() {}
    protected User(String username, String phone, String passwordHash) {
        this.username = username; this.phone = phone; this.passwordHash = passwordHash;
    }

    @JsonIgnore public abstract String getRole();        // "MEMBER" / "ADMIN"
    @JsonIgnore public abstract String getDashboard();   // POLYMORPHISM: each subclass overrides
    @JsonIgnore public abstract String getAccountType();   // DONOR / RECEIVER / ADMIN

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String u) { this.username = u; }
    public String getPhone() { return phone; }
    public void setPhone(String p) { this.phone = p; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String h) { this.passwordHash = h; }
    public boolean isBlocked() { return blocked; }
    public void setBlocked(boolean b) { this.blocked = b; }
}
