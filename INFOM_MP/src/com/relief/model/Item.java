package com.relief.model;

import java.time.LocalDate;

public class Item {
    private String itemCode;
    private String itemName;
    private String category;
    private String unit;
    private String packSpec;
    private String itemStat;
    private LocalDate regDate;

    public Item() {}

    public Item(String itemCode, String itemName, String category, String unit,
                String packSpec, String itemStat, LocalDate regDate) {
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.category = category;
        this.unit = unit;
        this.packSpec = packSpec;
        this.itemStat = itemStat;
        this.regDate = regDate;
    }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getPackSpec() { return packSpec; }
    public void setPackSpec(String packSpec) { this.packSpec = packSpec; }

    public String getItemStat() { return itemStat; }
    public void setItemStat(String itemStat) { this.itemStat = itemStat; }

    public LocalDate getRegDate() { return regDate; }
    public void setRegDate(LocalDate regDate) { this.regDate = regDate; }
}