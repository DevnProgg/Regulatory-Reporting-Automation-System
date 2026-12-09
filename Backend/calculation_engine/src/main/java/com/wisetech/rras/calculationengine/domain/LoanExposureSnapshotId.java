package com.wisetech.rras.calculationengine.domain;

import java.io.Serializable;
import java.util.Objects;

public class LoanExposureSnapshotId implements Serializable {
    private int snapshotId;
    private Long loanId;
    public LoanExposureSnapshotId() {}
    public LoanExposureSnapshotId(int snapshotId, Long loanId) { this.snapshotId = snapshotId; this.loanId = loanId; }
    public int getSnapshotId() { return snapshotId; }
    public Long getLoanId() { return loanId; }
    public void setSnapshotId(int snapshotId) { this.snapshotId = snapshotId; }
    public void setLoanId(Long loanId) { this.loanId = loanId; }
    @Override public boolean equals(Object o){ if(this==o) return true; if(!(o instanceof LoanExposureSnapshotId that)) return false; return snapshotId==that.snapshotId && Objects.equals(loanId, that.loanId); }
    @Override public int hashCode(){ return Objects.hash(snapshotId, loanId); }
}
