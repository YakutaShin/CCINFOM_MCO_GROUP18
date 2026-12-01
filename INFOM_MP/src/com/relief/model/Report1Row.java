package com.relief.model;

public class Report1Row {
    private String itemCode;
    private String itemName;
    private String category;
    private String unit;
    private String itemStat;
    private int lotCount;
    private int distinctDocCount;
    private int acceptedQty;

    public Report1Row(String itemCode, String itemName, String category, String unit,
                      String itemStat, int lotCount, int distinctDocCount, int acceptedQty) {
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.category = category;
        this.unit = unit;
        this.itemStat = itemStat;
        this.lotCount = lotCount;
        this.distinctDocCount = distinctDocCount;
        this.acceptedQty = acceptedQty;
    }

    public String getItemCode() { return itemCode; }
    public String getItemName() { return itemName; }
    public String getCategory() { return category; }
    public String getUnit() { return unit; }
    public String getItemStat() { return itemStat; }
    public int getLotCount() { return lotCount; }
    public int getDistinctDocCount() { return distinctDocCount; }
    public int getAcceptedQty() { return acceptedQty; }
}