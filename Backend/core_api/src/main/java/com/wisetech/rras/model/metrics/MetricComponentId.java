package com.wisetech.rras.model.metrics;
import java.io.Serializable; import java.util.Objects;
public class MetricComponentId implements Serializable {
    private int snapshotId; private Long loanId;
    public MetricComponentId() {} public MetricComponentId(int snapshotId, Long loanId){this.snapshotId=snapshotId; this.loanId=loanId;}
    public int getSnapshotId(){return snapshotId;} public void setSnapshotId(int v){this.snapshotId=v;}
    public Long getLoanId(){return loanId;} public void setLoanId(Long v){this.loanId=v;}
    @Override public boolean equals(Object o){ if(this==o) return true; if(!(o instanceof MetricComponentId t)) return false; return snapshotId==t.snapshotId && Objects.equals(loanId,t.loanId); }
    @Override public int hashCode(){ return Objects.hash(snapshotId, loanId); }
}
