package com.relief.model;

import java.time.LocalDate;

/** Report 4 inputs. from/to required (inclusive, on actual destination receipt time). siteNo/itemCode/category optional. minReceived = minimum group received quantity (0 keeps zero-receipt groups). */
public class Report4Criteria {
    private LocalDate from;
    private LocalDate to;
    private String siteNo;
    private String itemCode;
    private String category;
    private long minReceived;

    public Report4Criteria() {}

    public Report4Criteria(LocalDate from, LocalDate to, String siteNo, String itemCode, String category, long minReceived) {
        this.from = from;
        this.to = to;
        this.siteNo = siteNo;
        this.itemCode = itemCode;
        this.category = category;
        this.minReceived = minReceived;
    }

    public LocalDate getFrom() { return from; }
    public void setFrom(LocalDate from) { this.from = from; }

    public LocalDate getTo() { return to; }
    public void setTo(LocalDate to) { this.to = to; }

    public String getSiteNo() { return siteNo; }
    public void setSiteNo(String siteNo) { this.siteNo = siteNo; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public long getMinReceived() { return minReceived; }
    public void setMinReceived(long minReceived) { this.minReceived = minReceived; }

}
