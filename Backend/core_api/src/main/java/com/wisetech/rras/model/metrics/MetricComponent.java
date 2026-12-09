package com.wisetech.rras.model.metrics;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "metric_components", schema = "metrics")
@IdClass(MetricComponentId.class)
public class MetricComponent {
    @Id @Column(name = "snapshot_id") private int snapshotId;
    @Id @Column(name = "loan_id") private Long loanId;
    @Column(name = "exposure_amount", nullable = false) private BigDecimal exposureAmount;
    @Column(name = "risk_weight", nullable = false) private BigDecimal riskWeight;
    @Column(name = "rwa_value", nullable = false) private BigDecimal rwaValue;
    @Column(name = "ecl_amount") private BigDecimal eclAmount;
    @Column(name = "ecl_stage") private Integer eclStage;
    @Column(name = "provision_amount") private BigDecimal provisionAmount;
    public MetricComponent() {}
    public static Builder builder(){ return new Builder(); }
    public static class Builder { private final MetricComponent o=new MetricComponent();
        public Builder snapshotId(int v){o.snapshotId=v; return this;} public Builder loanId(Long v){o.loanId=v; return this;}
        public Builder exposureAmount(BigDecimal v){o.exposureAmount=v; return this;} public Builder riskWeight(BigDecimal v){o.riskWeight=v; return this;}
        public Builder rwaValue(BigDecimal v){o.rwaValue=v; return this;} public Builder eclAmount(BigDecimal v){o.eclAmount=v; return this;}
        public Builder eclStage(Integer v){o.eclStage=v; return this;} public Builder provisionAmount(BigDecimal v){o.provisionAmount=v; return this;}
        public MetricComponent build(){ return o; } }
    public int getSnapshotId(){return snapshotId;} public void setSnapshotId(int v){this.snapshotId=v;}
    public Long getLoanId(){return loanId;} public void setLoanId(Long v){this.loanId=v;}
    public BigDecimal getExposureAmount(){return exposureAmount;} public void setExposureAmount(BigDecimal v){this.exposureAmount=v;}
    public BigDecimal getRiskWeight(){return riskWeight;} public void setRiskWeight(BigDecimal v){this.riskWeight=v;}
    public BigDecimal getRwaValue(){return rwaValue;} public void setRwaValue(BigDecimal v){this.rwaValue=v;}
    public BigDecimal getEclAmount(){return eclAmount;} public void setEclAmount(BigDecimal v){this.eclAmount=v;}
    public Integer getEclStage(){return eclStage;} public void setEclStage(Integer v){this.eclStage=v;}
    public BigDecimal getProvisionAmount(){return provisionAmount;} public void setProvisionAmount(BigDecimal v){this.provisionAmount=v;}
}
