package com.relief.model;

import java.time.LocalDate;

public class SearchCriteria {
    private String dispNo;
    private Integer lineNo;
    private String siteNo;
    private String lotNo;
    private String itemCode;
    private String ackRef;
    private String receiver;
    private DateBasis basis;
    private LocalDate from;
    private LocalDate to;

    public SearchCriteria() {}

    public SearchCriteria(String dispNo, Integer lineNo, String siteNo, String lotNo, String itemCode, String ackRef, String receiver, DateBasis basis, LocalDate from, LocalDate to) {
        this.dispNo = dispNo;
        this.lineNo = lineNo;
        this.siteNo = siteNo;
        this.lotNo = lotNo;
        this.itemCode = itemCode;
        this.ackRef = ackRef;
        this.receiver = receiver;
        this.basis = basis;
        this.from = from;
        this.to = to;
    }

    public String getDispNo() { return dispNo; }
    public void setDispNo(String dispNo) { this.dispNo = dispNo; }

    public Integer getLineNo() { return lineNo; }
    public void setLineNo(Integer lineNo) { this.lineNo = lineNo; }

    public String getSiteNo() { return siteNo; }
    public void setSiteNo(String siteNo) { this.siteNo = siteNo; }

    public String getLotNo() { return lotNo; }
    public void setLotNo(String lotNo) { this.lotNo = lotNo; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public String getAckRef() { return ackRef; }
    public void setAckRef(String ackRef) { this.ackRef = ackRef; }

    public String getReceiver() { return receiver; }
    public void setReceiver(String receiver) { this.receiver = receiver; }

    public DateBasis getBasis() { return basis; }
    public void setBasis(DateBasis basis) { this.basis = basis; }

    public LocalDate getFrom() { return from; }
    public void setFrom(LocalDate from) { this.from = from; }

    public LocalDate getTo() { return to; }
    public void setTo(LocalDate to) { this.to = to; }

    public enum DateBasis {
        RECVAT("c.recvat", "actual destination receipt time (RECVAT)"),
        RECORDAT("c.recordat", "acknowledgment recording time (RECORDAT)");

        public final String column;
        public final String label;
        DateBasis(String column, String label) { this.column = column; this.label = label; }
    }
}
