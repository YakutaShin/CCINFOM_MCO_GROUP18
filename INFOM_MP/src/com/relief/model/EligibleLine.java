package com.relief.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A positively released DELIVERY line that has no final acknowledgment yet (receipt = UNKNOWN). */
public class EligibleLine {
    private String dispNo;
    private int lineNo;
    private String siteNo;
    private String siteName;
    private String lotNo;
    private String itemCode;
    private String itemName;
    private String unit;
    private String packSpec;
    private int relQty;
    private LocalDateTime release;

    public EligibleLine() {}

    public EligibleLine(String dispNo, int lineNo, String siteNo, String siteName, String lotNo, String itemCode, String itemName, String unit, String packSpec, int relQty, LocalDateTime release) {
        this.dispNo = dispNo;
        this.lineNo = lineNo;
        this.siteNo = siteNo;
        this.siteName = siteName;
        this.lotNo = lotNo;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.unit = unit;
        this.packSpec = packSpec;
        this.relQty = relQty;
        this.release = release;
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

    public int getRelQty() { return relQty; }
    public void setRelQty(int relQty) { this.relQty = relQty; }

    public LocalDateTime getRelease() { return release; }
    public void setRelease(LocalDateTime release) { this.release = release; }

}
