package com.relief.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** One line of the acknowledgment listing (columns required by the case). */
public class ConfirmationRow {
    private String dispNo;
    private int lineNo;
    private String siteNo;
    private String siteName;
    private String itemCode;
    private String itemName;
    private String unit;
    private int relQty;
    private int recvQty;
    private int dmgQty;
    private LocalDateTime recvAt;
    private LocalDateTime recordAt;
    private String received;
    private String ackRef;

    public ConfirmationRow() {}

    public ConfirmationRow(String dispNo, int lineNo, String siteNo, String siteName, String itemCode, String itemName, String unit, int relQty, int recvQty, int dmgQty, LocalDateTime recvAt, LocalDateTime recordAt, String received, String ackRef) {
        this.dispNo = dispNo;
        this.lineNo = lineNo;
        this.siteNo = siteNo;
        this.siteName = siteName;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.unit = unit;
        this.relQty = relQty;
        this.recvQty = recvQty;
        this.dmgQty = dmgQty;
        this.recvAt = recvAt;
        this.recordAt = recordAt;
        this.received = received;
        this.ackRef = ackRef;
    }

    public String getDispNo() { return dispNo; }
    public void setDispNo(String dispNo) { this.dispNo = dispNo; }

    public int getLineNo() { return lineNo; }
    public void setLineNo(int lineNo) { this.lineNo = lineNo; }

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

    public int getRelQty() { return relQty; }
    public void setRelQty(int relQty) { this.relQty = relQty; }

    public int getRecvQty() { return recvQty; }
    public void setRecvQty(int recvQty) { this.recvQty = recvQty; }

    public int getDmgQty() { return dmgQty; }
    public void setDmgQty(int dmgQty) { this.dmgQty = dmgQty; }

    public LocalDateTime getRecvAt() { return recvAt; }
    public void setRecvAt(LocalDateTime recvAt) { this.recvAt = recvAt; }

    public LocalDateTime getRecordAt() { return recordAt; }
    public void setRecordAt(LocalDateTime recordAt) { this.recordAt = recordAt; }

    public String getReceived() { return received; }
    public void setReceived(String received) { this.received = received; }

    public String getAckRef() { return ackRef; }
    public void setAckRef(String ackRef) { this.ackRef = ackRef; }

}
