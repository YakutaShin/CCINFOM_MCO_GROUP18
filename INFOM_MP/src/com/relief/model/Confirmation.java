package com.relief.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** One row of CONFIRMATIONS. Naming trap from the case: received = NAME of the receiving person (text); recvAt = actual destination receipt time (RECVAT); recordAt = recording time (RECORDAT). remarks may be null. */
public class Confirmation {
    private String dispNo;
    private int lineNo;
    private LocalDateTime recvAt;
    private LocalDateTime recordAt;
    private int recvQty;
    private int dmgQty;
    private String received;
    private String ackRef;
    private String remarks;

    public Confirmation() {}

    public Confirmation(String dispNo, int lineNo, LocalDateTime recvAt, LocalDateTime recordAt, int recvQty, int dmgQty, String received, String ackRef, String remarks) {
        this.dispNo = dispNo;
        this.lineNo = lineNo;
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

}
