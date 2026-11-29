package com.blooddonner.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class ContactRequest implements HasId {
    private String id = UUID.randomUUID().toString();
    private String receiverUserId, receiverName, donorProfileId, donorUserId;
    private String hospital, neededDate, urgency, spamRisk, requestId;
    private boolean sos, verifiedHospital;
    private LocalDateTime donatedAt;   // when the receiver confirmed "রক্ত পেয়েছি"
    private Status status = Status.PENDING;
    private LocalDateTime createdAt = LocalDateTime.now();

    public String getId() { return id; }
    public void setId(String v) { id = v; }
    public LocalDateTime getDonatedAt() { return donatedAt; }
public void setDonatedAt(LocalDateTime v) { donatedAt = v; }
    public String getReceiverUserId() { return receiverUserId; }
    public void setReceiverUserId(String v) { receiverUserId = v; }
    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String v) { receiverName = v; }
    public String getDonorProfileId() { return donorProfileId; }
    public void setDonorProfileId(String v) { donorProfileId = v; }
    public String getDonorUserId() { return donorUserId; }
    public void setDonorUserId(String v) { donorUserId = v; }
    public String getHospital() { return hospital; }
    public void setHospital(String v) { hospital = v; }
    public String getNeededDate() { return neededDate; }
    public void setNeededDate(String v) { neededDate = v; }
    public String getUrgency() { return urgency; }
    public void setUrgency(String v) { urgency = v; }
    public String getSpamRisk() { return spamRisk; }
    public void setSpamRisk(String v) { spamRisk = v; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String v) { requestId = v; }
    public boolean isSos() { return sos; }
    public void setSos(boolean v) { sos = v; }
    public boolean isVerifiedHospital() { return verifiedHospital; }
    public void setVerifiedHospital(boolean v) { verifiedHospital = v; }
    public Status getStatus() { return status; }
    public void setStatus(Status v) { status = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { createdAt = v; }
}
