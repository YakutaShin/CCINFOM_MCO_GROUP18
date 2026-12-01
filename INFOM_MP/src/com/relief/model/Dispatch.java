package com.relief.model;

import java.time.LocalDateTime;

public class Dispatch {
    private String dispNo;
    private String siteNo;
    private String dispType;
    private LocalDateTime created;
    private LocalDateTime planAt;
    private LocalDateTime release;
    private String dispStat;
    private String vehicle;
    private String carrier;
    private String pickupBy;
    private String authRef;
    private String remarks;

    // Joined display helper
    private String siteName;

    public Dispatch() {}

    public Dispatch(String dispNo, String siteNo, String dispType, LocalDateTime created,
                    LocalDateTime planAt, LocalDateTime release, String dispStat,
                    String vehicle, String carrier, String pickupBy, String authRef, String remarks) {
        this.dispNo = dispNo;
        this.siteNo = siteNo;
        this.dispType = dispType;
        this.created = created;
        this.planAt = planAt;
        this.release = release;
        this.dispStat = dispStat;
        this.vehicle = vehicle;
        this.carrier = carrier;
        this.pickupBy = pickupBy;
        this.authRef = authRef;
        this.remarks = remarks;
    }

    public String getDispNo() { return dispNo; }
    public void setDispNo(String dispNo) { this.dispNo = dispNo; }

    public String getSiteNo() { return siteNo; }
    public void setSiteNo(String siteNo) { this.siteNo = siteNo; }

    public String getDispType() { return dispType; }
    public void setDispType(String dispType) { this.dispType = dispType; }

    public LocalDateTime getCreated() { return created; }
    public void setCreated(LocalDateTime created) { this.created = created; }

    public LocalDateTime getPlanAt() { return planAt; }
    public void setPlanAt(LocalDateTime planAt) { this.planAt = planAt; }

    public LocalDateTime getRelease() { return release; }
    public void setRelease(LocalDateTime release) { this.release = release; }

    public String getDispStat() { return dispStat; }
    public void setDispStat(String dispStat) { this.dispStat = dispStat; }

    public String getVehicle() { return vehicle; }
    public void setVehicle(String vehicle) { this.vehicle = vehicle; }

    public String getCarrier() { return carrier; }
    public void setCarrier(String carrier) { this.carrier = carrier; }

    public String getPickupBy() { return pickupBy; }
    public void setPickupBy(String pickupBy) { this.pickupBy = pickupBy; }

    public String getAuthRef() { return authRef; }
    public void setAuthRef(String authRef) { this.authRef = authRef; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }
}