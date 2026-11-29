package com.blooddonner.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class DonorProfile implements HasId {
    private String id = UUID.randomUUID().toString();
    private String userId, name, phone, bloodGroup;
    private String address;      // private: never sent to receivers
    private String area;         // approximate area: shown in search
    private String nidFile, medicalFile, rejectReason;
    private int age;
    private int donationCount;               // confirmed donations (used for badges later)
    private double lat, lng;
    private LocalDateTime lastDonation;      // optional
    private Status status = Status.PENDING;
    private boolean available = true;        // donor can switch off any time

    public String getId() { return id; }
    public void setId(String v) { id = v; }
    public String getUserId() { return userId; }
    public void setUserId(String v) { userId = v; }
    public String getName() { return name; }
    public void setName(String v) { name = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { phone = v; }
    public String getBloodGroup() { return bloodGroup; }
    public void setBloodGroup(String v) { bloodGroup = v; }
    public String getAddress() { return address; }
    public void setAddress(String v) { address = v; }
    public String getArea() { return area; }
    public void setArea(String v) { area = v; }
    public String getNidFile() { return nidFile; }
    public void setNidFile(String v) { nidFile = v; }
    public String getMedicalFile() { return medicalFile; }
    public void setMedicalFile(String v) { medicalFile = v; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String v) { rejectReason = v; }
    public int getAge() { return age; }
    public void setAge(int v) { age = v; }
    public double getLat() { return lat; }
    public void setLat(double v) { lat = v; }
    public double getLng() { return lng; }
    public void setLng(double v) { lng = v; }
    public LocalDateTime getLastDonation() { return lastDonation; }
    public void setLastDonation(LocalDateTime v) { lastDonation = v; }
    public Status getStatus() { return status; }
    public void setStatus(Status v) { status = v; }
    public int getDonationCount() { return donationCount; }
    public void setDonationCount(int v) { donationCount = v; }
    public boolean isAvailable() { return available; }
    public void setAvailable(boolean v) { available = v; }
}
