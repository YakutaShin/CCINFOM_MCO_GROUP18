package com.relief.model;

import java.sql.Timestamp;

public class Report2Row {
    private String siteRef;
    private String siteName;
    private String siteType;
    private String siteStat;
    private String brgyCode;
    private String brgyName;
    private String cityCode;
    private String cityName;
    private int dispatchCount;
    private Timestamp earliestCreated;
    private Timestamp latestCreated;

    public Report2Row() {}

    public Report2Row(String siteRef, String siteName, String siteType, String siteStat,
                      String brgyCode, String brgyName, String cityCode, String cityName,
                      int dispatchCount, Timestamp earliestCreated, Timestamp latestCreated) {
        this.siteRef = siteRef;
        this.siteName = siteName;
        this.siteType = siteType;
        this.siteStat = siteStat;
        this.brgyCode = brgyCode;
        this.brgyName = brgyName;
        this.cityCode = cityCode;
        this.cityName = cityName;
        this.dispatchCount = dispatchCount;
        this.earliestCreated = earliestCreated;
        this.latestCreated = latestCreated;
    }

    public String getSiteRef() { return siteRef; }
    public void setSiteRef(String siteRef) { this.siteRef = siteRef; }

    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }

    public String getSiteType() { return siteType; }
    public void setSiteType(String siteType) { this.siteType = siteType; }

    public String getSiteStat() { return siteStat; }
    public void setSiteStat(String siteStat) { this.siteStat = siteStat; }

    public String getBrgyCode() { return brgyCode; }
    public void setBrgyCode(String brgyCode) { this.brgyCode = brgyCode; }

    public String getBrgyName() { return brgyName; }
    public void setBrgyName(String brgyName) { this.brgyName = brgyName; }

    public String getCityCode() { return cityCode; }
    public void setCityCode(String cityCode) { this.cityCode = cityCode; }

    public String getCityName() { return cityName; }
    public void setCityName(String cityName) { this.cityName = cityName; }

    public int getDispatchCount() { return dispatchCount; }
    public void setDispatchCount(int dispatchCount) { this.dispatchCount = dispatchCount; }

    public Timestamp getEarliestCreated() { return earliestCreated; }
    public void setEarliestCreated(Timestamp earliestCreated) { this.earliestCreated = earliestCreated; }

    public Timestamp getLatestCreated() { return latestCreated; }
    public void setLatestCreated(Timestamp latestCreated) { this.latestCreated = latestCreated; }
}