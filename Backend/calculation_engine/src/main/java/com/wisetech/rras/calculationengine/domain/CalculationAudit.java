package com.wisetech.rras.calculationengine.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.ZonedDateTime;

@Entity
@Table(name = "calculation_audit", schema = "metrics")
public class CalculationAudit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private long auditId;
    @Column(name = "snapshot_id", nullable = false)
    private int snapshotId;
    @Column(name = "calculation_step", nullable = false, length = 100)
    private String calculationStep;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "input_data", columnDefinition = "jsonb")
    private String inputData;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "output_data", columnDefinition = "jsonb")
    private String outputData;
    @Column(name = "calculation_rule", columnDefinition = "TEXT")
    private String calculationRule;
    @Column(name = "executed_at")
    private ZonedDateTime executedAt = ZonedDateTime.now();
    @Column(name = "execution_time_ms")
    private Integer executionTimeMs;

    public CalculationAudit() {}

    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private final CalculationAudit o = new CalculationAudit();
        public Builder snapshotId(int v){o.snapshotId=v; return this;}
        public Builder calculationStep(String v){o.calculationStep=v; return this;}
        public Builder inputData(String v){o.inputData=v; return this;}
        public Builder outputData(String v){o.outputData=v; return this;}
        public Builder calculationRule(String v){o.calculationRule=v; return this;}
        public Builder executionTimeMs(Integer v){o.executionTimeMs=v; return this;}
        public Builder executedAt(ZonedDateTime v){o.executedAt=v; return this;}
        public CalculationAudit build(){ if(o.executedAt==null) o.executedAt=ZonedDateTime.now(); return o; }
    }

    public long getAuditId() { return auditId; }
    public int getSnapshotId() { return snapshotId; }
    public String getCalculationStep() { return calculationStep; }
    public String getInputData() { return inputData; }
    public String getOutputData() { return outputData; }
    public String getCalculationRule() { return calculationRule; }
    public ZonedDateTime getExecutedAt() { return executedAt; }
    public Integer getExecutionTimeMs() { return executionTimeMs; }
    public void setAuditId(long auditId) { this.auditId = auditId; }
    public void setSnapshotId(int snapshotId) { this.snapshotId = snapshotId; }
    public void setCalculationStep(String calculationStep) { this.calculationStep = calculationStep; }
    public void setInputData(String inputData) { this.inputData = inputData; }
    public void setOutputData(String outputData) { this.outputData = outputData; }
    public void setCalculationRule(String calculationRule) { this.calculationRule = calculationRule; }
    public void setExecutedAt(ZonedDateTime executedAt) { this.executedAt = executedAt; }
    public void setExecutionTimeMs(Integer executionTimeMs) { this.executionTimeMs = executionTimeMs; }
}
