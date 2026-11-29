package com.blooddonner.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** INHERITANCE + POLYMORPHISM: a hospital / blood bank account. Admin can mark it "verified". */
public class Hospital extends User {
    public static final String TYPE = "HOSPITAL";
    private String orgName;
    private boolean verified;
    private String licenseFile;               // uploaded document (image / PDF)
private String verifyStatus = "NONE";     // NONE, PENDING, APPROVED, REJECTED
private String rejectReason;

    public Hospital() {}
    public Hospital(String username, String phone, String hash, String orgName) {
        super(username, phone, hash);
        this.orgName = orgName;
    }

    @Override @JsonIgnore public String getRole() { return "HOSPITAL"; }
    @Override @JsonIgnore public String getAccountType() { return TYPE; }
    @Override @JsonIgnore public String getDashboard() { return "receiver"; }

    public String getOrgName() { return orgName; }
    public void setOrgName(String v) { orgName = v; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean v) { verified = v; }
    public String getLicenseFile() { return licenseFile; }
public void setLicenseFile(String v) { licenseFile = v; }
public String getVerifyStatus() { return verifyStatus; }
public void setVerifyStatus(String v) { verifyStatus = v; }
public String getRejectReason() { return rejectReason; }
public void setRejectReason(String v) { rejectReason = v; }
}
