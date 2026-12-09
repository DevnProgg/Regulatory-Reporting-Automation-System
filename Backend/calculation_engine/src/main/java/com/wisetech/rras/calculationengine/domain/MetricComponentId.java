package com.wisetech.rras.calculationengine.domain;

import java.io.Serializable;
import java.util.Objects;

public class MetricComponentId implements Serializable {
    private int snapshotId;
    private Long loanId;
    public MetricComponentId() {}
    public MetricComponentId(int snapshotId, Long loanId) { this.snapshotId = snapshotId; this.loanId = loanId; }
    public int getSnapshotId() { return snapshotId; }
    public Long getLoanId() { return loanId; }
    public void setSnapshotId(int snapshotId) { this.snapshotId = snapshotId; }
    public void setLoanId(Long loanId) { this.loanId = loanId; }
    @Override public boolean equals(Object o){ if(this==o) return true; if(!(o instanceof MetricComponentId that)) return false; return snapshotId==that.snapshotId && Objects.equals(loanId, that.loanId); }
    @Override public int hashCode(){ return Objects.hash(snapshotId, loanId); }
}
