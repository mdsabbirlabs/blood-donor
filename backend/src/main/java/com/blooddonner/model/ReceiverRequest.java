package com.blooddonner.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ReceiverRequest implements HasId {
    private String id = UUID.randomUUID().toString();
    private String userId, name, phone, bloodGroup, hospital, area, reason, neededDate;
    private int age;
    private double lat, lng;
    private String aiUrgency, aiSpamRisk, aiNote;   // set by the AI check (may be null)
    private String medicalFile;   // uploaded medical report (image / PDF)
    public String getMedicalFile() { return medicalFile; }
public void setMedicalFile(String v) { medicalFile = v; }
    private boolean verifiedHospital;               // posted by an admin-verified hospital
    private boolean closed;                         // blood received, request finished
    private int sosLevel;                           // 0 = no SOS yet, 1 = 5 km, 2 = 10 km, 3 = 20 km
    private LocalDateTime sosAt;
    private List<String> notifiedDonors = new ArrayList<>();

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
    public String getHospital() { return hospital; }
    public void setHospital(String v) { hospital = v; }
    public String getArea() { return area; }
    public void setArea(String v) { area = v; }
    public String getReason() { return reason; }
    public void setReason(String v) { reason = v; }
    public String getNeededDate() { return neededDate; }
    public void setNeededDate(String v) { neededDate = v; }
    public int getAge() { return age; }
    public void setAge(int v) { age = v; }
    public double getLat() { return lat; }
    public void setLat(double v) { lat = v; }
    public double getLng() { return lng; }
    public void setLng(double v) { lng = v; }
    public String getAiUrgency() { return aiUrgency; }
    public void setAiUrgency(String v) { aiUrgency = v; }
    public String getAiSpamRisk() { return aiSpamRisk; }
    public void setAiSpamRisk(String v) { aiSpamRisk = v; }
    public String getAiNote() { return aiNote; }
    public void setAiNote(String v) { aiNote = v; }
    public boolean isVerifiedHospital() { return verifiedHospital; }
    public void setVerifiedHospital(boolean v) { verifiedHospital = v; }
    public boolean isClosed() { return closed; }
    public void setClosed(boolean v) { closed = v; }
    public int getSosLevel() { return sosLevel; }
    public void setSosLevel(int v) { sosLevel = v; }
    public LocalDateTime getSosAt() { return sosAt; }
    public void setSosAt(LocalDateTime v) { sosAt = v; }
    public List<String> getNotifiedDonors() { return notifiedDonors; }
    public void setNotifiedDonors(List<String> v) { notifiedDonors = v; }
}
