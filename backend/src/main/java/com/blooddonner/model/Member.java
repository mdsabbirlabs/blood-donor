package com.blooddonner.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** Logged-in user. Each account is EITHER a donor OR a receiver (chosen at signup). */
public class Member extends User {
    public static final String DONOR = "DONOR", RECEIVER = "RECEIVER";
    private String memberType = DONOR;

    public Member() {}
    public Member(String username, String phone, String hash, String memberType) {
        super(username, phone, hash);
        this.memberType = memberType;
    }

    @Override @JsonIgnore public String getRole() { return "MEMBER"; }
    @Override @JsonIgnore public String getAccountType() { return memberType; }
    @Override @JsonIgnore public String getDashboard() { return DONOR.equals(memberType) ? "donor" : "receiver"; }

    public String getMemberType() { return memberType; }
    public void setMemberType(String t) { this.memberType = t; }
}
