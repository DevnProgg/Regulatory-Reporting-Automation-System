package com.wisetech.rras.model.metrics;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.ZonedDateTime;

@Entity
@Table(name = "regulatory_metrics", schema = "metrics")
public class RegulatoryMetric {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @Column(name = "metric_id") private Long metricId;
    @Column(name = "snapshot_id", nullable = false) private int snapshotId;
    @Column(name = "metric_code", nullable = false, length = 50) private String metricCode;
    @Column(name = "value", nullable = false) private BigDecimal value;
    @Column(name = "unit", length = 20) private String unit;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "metadata") private String metadata;
    @Column(name = "calculated_at") private ZonedDateTime calculatedAt = ZonedDateTime.now();
    public RegulatoryMetric() {}
    public static Builder builder(){ return new Builder(); }
    public static class Builder { private final RegulatoryMetric o=new RegulatoryMetric();
        public Builder snapshotId(int v){o.snapshotId=v; return this;} public Builder metricCode(String v){o.metricCode=v; return this;}
        public Builder value(BigDecimal v){o.value=v; return this;} public Builder unit(String v){o.unit=v; return this;}
        public Builder metadata(String v){o.metadata=v; return this;} public Builder calculatedAt(ZonedDateTime v){o.calculatedAt=v; return this;}
        public RegulatoryMetric build(){ if(o.calculatedAt==null)o.calculatedAt=ZonedDateTime.now(); return o; } }
    public Long getMetricId(){return metricId;} public void setMetricId(Long v){this.metricId=v;}
    public int getSnapshotId(){return snapshotId;} public void setSnapshotId(int v){this.snapshotId=v;}
    public String getMetricCode(){return metricCode;} public void setMetricCode(String v){this.metricCode=v;}
    public BigDecimal getValue(){return value;} public void setValue(BigDecimal v){this.value=v;}
    public String getUnit(){return unit;} public void setUnit(String v){this.unit=v;}
    public String getMetadata(){return metadata;} public void setMetadata(String v){this.metadata=v;}
    public ZonedDateTime getCalculatedAt(){return calculatedAt;} public void setCalculatedAt(ZonedDateTime v){this.calculatedAt=v;}
}
