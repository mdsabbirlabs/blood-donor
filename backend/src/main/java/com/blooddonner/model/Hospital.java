package com.blooddonner.model;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** INHERITANCE + POLYMORPHISM: a hospital / blood bank account. Admin can mark it "verified". */
public class Hospital extends User {
    public static final String TYPE = "HOSPITAL";
    private String orgName;
    private boolean verified;
    private String licenseFile;               // uploaded document (image / PDF)
private String verifyStatus = "NONE";     // NONE, PENDING, APPROVED, REJECTED
private String rejectReason;
private String area;
private Double lat, lng;                                    // set by the hospital in its dashboard
private Map<String, Integer> stock = new LinkedHashMap<>(); // blood group -> bags
private String stockUpdatedAt;                              // "yyyy-MM-dd HH:mm"
private Map<String, String> lastAlert = new HashMap<>();    // blood group -> time of the last donor alert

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
public String getArea() { return area; }
public void setArea(String v) { area = v; }
public Double getLat() { return lat; }
public void setLat(Double v) { lat = v; }
public Double getLng() { return lng; }
public void setLng(Double v) { lng = v; }
public Map<String, Integer> getStock() { return stock; }
public void setStock(Map<String, Integer> v) { stock = v; }
public String getStockUpdatedAt() { return stockUpdatedAt; }
public void setStockUpdatedAt(String v) { stockUpdatedAt = v; }
public Map<String, String> getLastAlert() { return lastAlert; }
public void setLastAlert(Map<String, String> v) { lastAlert = v; }
}
