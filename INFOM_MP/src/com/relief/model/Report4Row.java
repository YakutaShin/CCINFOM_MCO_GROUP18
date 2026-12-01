package com.relief.model;

/** One row of Report 4: one site and one item, built only from acknowledged delivery lines. */
public class Report4Row {
    private String siteNo;
    private String siteName;
    private String itemCode;
    private String itemName;
    private String unit;
    private long ackLines;
    private long released;
    private long received;
    private long damaged;
    private long shortage;
    private long undamaged;

    public Report4Row() {}

    public Report4Row(String siteNo, String siteName, String itemCode, String itemName, String unit, long ackLines, long released, long received, long damaged, long shortage, long undamaged) {
        this.siteNo = siteNo;
        this.siteName = siteName;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.unit = unit;
        this.ackLines = ackLines;
        this.released = released;
        this.received = received;
        this.damaged = damaged;
        this.shortage = shortage;
        this.undamaged = undamaged;
    }

    public String getSiteNo() { return siteNo; }
    public void setSiteNo(String siteNo) { this.siteNo = siteNo; }

    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public long getAckLines() { return ackLines; }
    public void setAckLines(long ackLines) { this.ackLines = ackLines; }

    public long getReleased() { return released; }
    public void setReleased(long released) { this.released = released; }

    public long getReceived() { return received; }
    public void setReceived(long received) { this.received = received; }

    public long getDamaged() { return damaged; }
    public void setDamaged(long damaged) { this.damaged = damaged; }

    public long getShortage() { return shortage; }
    public void setShortage(long shortage) { this.shortage = shortage; }

    public long getUndamaged() { return undamaged; }
    public void setUndamaged(long undamaged) { this.undamaged = undamaged; }

}
