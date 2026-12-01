package com.relief.model;

public class Site {
    private int siteId;
    private String siteRef;
    private String siteName;
    private String siteType;
    private String brgyCode;
    private String brgyName;
    private String cityCode;
    private String cityName;
    private String address;
    private String contact;
    private String phone;
    private String siteStat;

    public Site() {}

    public Site(int siteId, String siteRef, String siteName, String siteType,
                String brgyCode, String brgyName, String cityCode, String cityName,
                String address, String contact, String phone, String siteStat) {
        this.siteId = siteId;
        this.siteRef = siteRef;
        this.siteName = siteName;
        this.siteType = siteType;
        this.brgyCode = brgyCode;
        this.brgyName = brgyName;
        this.cityCode = cityCode;
        this.cityName = cityName;
        this.address = address;
        this.contact = contact;
        this.phone = phone;
        this.siteStat = siteStat;
    }

    public int getSiteId() { return siteId; }
    public void setSiteId(int siteId) { this.siteId = siteId; }

    public String getSiteRef() { return siteRef; }
    public void setSiteRef(String siteRef) { this.siteRef = siteRef; }

    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }

    public String getSiteType() { return siteType; }
    public void setSiteType(String siteType) { this.siteType = siteType; }

    public String getBrgyCode() { return brgyCode; }
    public void setBrgyCode(String brgyCode) { this.brgyCode = brgyCode; }

    public String getBrgyName() { return brgyName; }
    public void setBrgyName(String brgyName) { this.brgyName = brgyName; }

    public String getCityCode() { return cityCode; }
    public void setCityCode(String cityCode) { this.cityCode = cityCode; }

    public String getCityName() { return cityName; }
    public void setCityName(String cityName) { this.cityName = cityName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getSiteStat() { return siteStat; }
    public void setSiteStat(String siteStat) { this.siteStat = siteStat; }
}