package com.wisetech.rras.calculationengine.domain;

import com.wisetech.rras.calculationengine.enums.CalculationType;
import com.wisetech.rras.calculationengine.enums.RunStatus;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.ZonedDateTime;

@Entity
@Table(name = "snapshot_runs", schema = "snapshots")
public class SnapshotRun {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @Column(name = "snapshot_id")
    private int snapshotId;
    @Column(name = "snapshot_date", nullable = false) private LocalDate snapshotDate;
    @Enumerated(EnumType.STRING) @Column(name = "calculation_type", nullable = false) private CalculationType calculationType;
    @Enumerated(EnumType.STRING) @Column(name = "status") private RunStatus status = RunStatus.DRAFT;
    @Column(name = "initiated_by") private String initiatedBy;
    @Column(name = "created_at") private ZonedDateTime createdAt = ZonedDateTime.now();
    @Column(name = "validated_at") private ZonedDateTime validatedAt;
    @Column(name = "calculated_at") private ZonedDateTime calculatedAt;
    @Column(name = "approved_at") private ZonedDateTime approvedAt;

    public SnapshotRun() {}
    public static Builder builder(){ return new Builder(); }
    public static class Builder {
        private final SnapshotRun o = new SnapshotRun();
        public Builder snapshotDate(LocalDate v){o.snapshotDate=v; return this;}
        public Builder calculationType(CalculationType v){o.calculationType=v; return this;}
        public Builder status(RunStatus v){o.status=v; return this;}
        public Builder initiatedBy(String v){o.initiatedBy=v; return this;}
        public Builder createdAt(ZonedDateTime v){o.createdAt=v; return this;}
        public Builder validatedAt(ZonedDateTime v){o.validatedAt=v; return this;}
        public Builder calculatedAt(ZonedDateTime v){o.calculatedAt=v; return this;}
        public Builder approvedAt(ZonedDateTime v){o.approvedAt=v; return this;}
        public SnapshotRun build(){ if(o.status==null) o.status=RunStatus.DRAFT; if(o.createdAt==null) o.createdAt=ZonedDateTime.now(); return o; }
    }

    public int getSnapshotId(){return snapshotId;} public void setSnapshotId(int v){this.snapshotId=v;}
    public LocalDate getSnapshotDate(){return snapshotDate;} public void setSnapshotDate(LocalDate v){this.snapshotDate=v;}
    public CalculationType getCalculationType(){return calculationType;} public void setCalculationType(CalculationType v){this.calculationType=v;}
    public RunStatus getStatus(){return status;} public void setStatus(RunStatus v){this.status=v;}
    public String getInitiatedBy(){return initiatedBy;} public void setInitiatedBy(String v){this.initiatedBy=v;}
    public ZonedDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(ZonedDateTime v){this.createdAt=v;}
    public ZonedDateTime getValidatedAt(){return validatedAt;} public void setValidatedAt(ZonedDateTime v){this.validatedAt=v;}
    public ZonedDateTime getCalculatedAt(){return calculatedAt;} public void setCalculatedAt(ZonedDateTime v){this.calculatedAt=v;}
    public ZonedDateTime getApprovedAt(){return approvedAt;} public void setApprovedAt(ZonedDateTime v){this.approvedAt=v;}
}
