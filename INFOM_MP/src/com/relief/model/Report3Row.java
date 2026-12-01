package com.relief.model;

public class Report3Row {
    private String itemCode;
    private String itemName;
    private String unit;
    private String dispType;
    private int positiveLineCount;
    private int distinctDispatchCount;
    private int distinctLotCount;
    private int totalReleasedQty;

    public Report3Row(String itemCode, String itemName, String unit, String dispType,
                      int positiveLineCount, int distinctDispatchCount,
                      int distinctLotCount, int totalReleasedQty) {
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.unit = unit;
        this.dispType = dispType;
        this.positiveLineCount = positiveLineCount;
        this.distinctDispatchCount = distinctDispatchCount;
        this.distinctLotCount = distinctLotCount;
        this.totalReleasedQty = totalReleasedQty;
    }

    public String getItemCode() { return itemCode; }
    public String getItemName() { return itemName; }
    public String getUnit() { return unit; }
    public String getDispType() { return dispType; }
    public int getPositiveLineCount() { return positiveLineCount; }
    public int getDistinctDispatchCount() { return distinctDispatchCount; }
    public int getDistinctLotCount() { return distinctLotCount; }
    public int getTotalReleasedQty() { return totalReleasedQty; }
}