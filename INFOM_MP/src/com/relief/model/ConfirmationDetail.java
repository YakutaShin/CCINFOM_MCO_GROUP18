package com.relief.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Everything shown when one acknowledgment is opened. */
public class ConfirmationDetail {
    private String dispNo;
    private int lineNo;
    private String siteNo;
    private String siteName;
    private String lotNo;
    private String itemCode;
    private String itemName;
    private String unit;
    private String packSpec;
    private String dispType;
    private String dispStat;
    private LocalDateTime release;
    private int relQty;
    private LocalDateTime recvAt;
    private LocalDateTime recordAt;
    private int recvQty;
    private int dmgQty;
    private String received;
    private String ackRef;
    private String remarks;

    public ConfirmationDetail() {}

    public ConfirmationDetail(String dispNo, int lineNo, String siteNo, String siteName, String lotNo, String itemCode, String itemName, String unit, String packSpec, String dispType, String dispStat, LocalDateTime release, int relQty, LocalDateTime recvAt, LocalDateTime recordAt, int recvQty, int dmgQty, String received, String ackRef, String remarks) {
        this.dispNo = dispNo;
        this.lineNo = lineNo;
        this.siteNo = siteNo;
        this.siteName = siteName;
        this.lotNo = lotNo;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.unit = unit;
        this.packSpec = packSpec;
        this.dispType = dispType;
        this.dispStat = dispStat;
        this.release = release;
        this.relQty = relQty;
        this.recvAt = recvAt;
        this.recordAt = recordAt;
        this.recvQty = recvQty;
        this.dmgQty = dmgQty;
        this.received = received;
        this.ackRef = ackRef;
        this.remarks = remarks;
    }

    public String getDispNo() { return dispNo; }
    public void setDispNo(String dispNo) { this.dispNo = dispNo; }

    public int getLineNo() { return lineNo; }
    public void setLineNo(int lineNo) { this.lineNo = lineNo; }

    public String getSiteNo() { return siteNo; }
    public void setSiteNo(String siteNo) { this.siteNo = siteNo; }

    public String getSiteName() { return siteName; }
    public void setSiteName(String siteName) { this.siteName = siteName; }

    public String getLotNo() { return lotNo; }
    public void setLotNo(String lotNo) { this.lotNo = lotNo; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getPackSpec() { return packSpec; }
    public void setPackSpec(String packSpec) { this.packSpec = packSpec; }

    public String getDispType() { return dispType; }
    public void setDispType(String dispType) { this.dispType = dispType; }

    public String getDispStat() { return dispStat; }
    public void setDispStat(String dispStat) { this.dispStat = dispStat; }

    public LocalDateTime getRelease() { return release; }
    public void setRelease(LocalDateTime release) { this.release = release; }

    public int getRelQty() { return relQty; }
    public void setRelQty(int relQty) { this.relQty = relQty; }

    public LocalDateTime getRecvAt() { return recvAt; }
    public void setRecvAt(LocalDateTime recvAt) { this.recvAt = recvAt; }

    public LocalDateTime getRecordAt() { return recordAt; }
    public void setRecordAt(LocalDateTime recordAt) { this.recordAt = recordAt; }

    public int getRecvQty() { return recvQty; }
    public void setRecvQty(int recvQty) { this.recvQty = recvQty; }

    public int getDmgQty() { return dmgQty; }
    public void setDmgQty(int dmgQty) { this.dmgQty = dmgQty; }

    public String getReceived() { return received; }
    public void setReceived(String received) { this.received = received; }

    public String getAckRef() { return ackRef; }
    public void setAckRef(String ackRef) { this.ackRef = ackRef; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    /** Released minus received. Different from damage: damaged goods DID arrive. */
    public int getShortage() { return relQty - recvQty; }

    /** Received minus damaged. */
    public int getUndamaged() { return recvQty - dmgQty; }

    public Confirmation toConfirmation() {
        return new Confirmation(dispNo, lineNo, recvAt, recordAt, recvQty, dmgQty, received, ackRef, remarks);
    }

}
