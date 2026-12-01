package com.relief.model;

public class DispatchLine {
    private String dispNo;
    private int lineNo;
    private String lotNo;
    private int planQty;
    private int relQty;
    private String remarks;

    // Joined display helpers
    private String itemCode;
    private String itemName;
    private String itemUnit;

    public DispatchLine() {}

    public DispatchLine(String dispNo, int lineNo, String lotNo, int planQty, int relQty, String remarks) {
        this.dispNo = dispNo;
        this.lineNo = lineNo;
        this.lotNo = lotNo;
        this.planQty = planQty;
        this.relQty = relQty;
        this.remarks = remarks;
    }

    public String getDispNo() { return dispNo; }
    public void setDispNo(String dispNo) { this.dispNo = dispNo; }

    public int getLineNo() { return lineNo; }
    public void setLineNo(int lineNo) { this.lineNo = lineNo; }

    public String getLotNo() { return lotNo; }
    public void setLotNo(String lotNo) { this.lotNo = lotNo; }

    public int getPlanQty() { return planQty; }
    public void setPlanQty(int planQty) { this.planQty = planQty; }

    public int getRelQty() { return relQty; }
    public void setRelQty(int relQty) { this.relQty = relQty; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getItemUnit() { return itemUnit; }
    public void setItemUnit(String itemUnit) { this.itemUnit = itemUnit; }
}