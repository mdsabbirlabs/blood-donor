package com.blooddonner.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

public class Admin extends User {
    public Admin() {}
    public Admin(String username, String phone, String hash) { super(username, phone, hash); }
    @Override @JsonIgnore public String getRole() { return "ADMIN"; }
    @Override @JsonIgnore public String getAccountType() { return "ADMIN"; }
    @Override @JsonIgnore public String getDashboard() { return "admin"; }
}
