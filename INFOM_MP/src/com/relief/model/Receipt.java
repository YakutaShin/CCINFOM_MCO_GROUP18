package com.relief.model;

import java.time.LocalDateTime;

public class Receipt {
    private String lotNo;
    private String recvRef;
    private String itemCode;
    private LocalDateTime received;
    private String source;
    private String srcType;
    private int qty;
    private String recvBy;
    private String remarks;

    // Display-only joined fields
    private String itemUnit;
    private int releasedQty;

    public Receipt() {}

    public Receipt(String lotNo, String recvRef, String itemCode, LocalDateTime received,
                   String source, String srcType, int qty, String recvBy, String remarks) {
        this.lotNo = lotNo;
        this.recvRef = recvRef;
        this.itemCode = itemCode;
        this.received = received;
        this.source = source;
        this.srcType = srcType;
        this.qty = qty;
        this.recvBy = recvBy;
        this.remarks = remarks;
    }

    public String getLotNo() { return lotNo; }
    public void setLotNo(String lotNo) { this.lotNo = lotNo; }

    public String getRecvRef() { return recvRef; }
    public void setRecvRef(String recvRef) { this.recvRef = recvRef; }

    public String getItemCode() { return itemCode; }
    public void setItemCode(String itemCode) { this.itemCode = itemCode; }

    public LocalDateTime getReceived() { return received; }
    public void setReceived(LocalDateTime received) { this.received = received; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getSrcType() { return srcType; }
    public void setSrcType(String srcType) { this.srcType = srcType; }

    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }

    public String getRecvBy() { return recvBy; }
    public void setRecvBy(String recvBy) { this.recvBy = recvBy; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getItemUnit() { return itemUnit; }
    public void setItemUnit(String itemUnit) { this.itemUnit = itemUnit; }

    public int getReleasedQty() { return releasedQty; }
    public void setReleasedQty(int releasedQty) { this.releasedQty = releasedQty; }
}