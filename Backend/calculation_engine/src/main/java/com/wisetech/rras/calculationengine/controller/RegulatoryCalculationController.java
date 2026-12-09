package com.wisetech.rras.calculationengine.controller;

import com.wisetech.rras.calculationengine.batch.ScheduledCalculationLauncher;
import com.wisetech.rras.calculationengine.domain.CalculationAudit;
import com.wisetech.rras.calculationengine.domain.RegulatoryMetric;
import com.wisetech.rras.calculationengine.domain.SnapshotRun;
import com.wisetech.rras.calculationengine.enums.CalculationType;
import com.wisetech.rras.calculationengine.repository.CalculationAuditRepository;
import com.wisetech.rras.calculationengine.repository.RegulatoryMetricRepository;
import com.wisetech.rras.calculationengine.repository.SnapshotRunRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/engine")
@CrossOrigin
public class RegulatoryCalculationController {

    private static final Logger log = LoggerFactory.getLogger(RegulatoryCalculationController.class);

    private final ScheduledCalculationLauncher jobLauncher;
    private final SnapshotRunRepository snapshotRunRepository;
    private final RegulatoryMetricRepository metricRepository;
    private final CalculationAuditRepository auditRepository;

    public RegulatoryCalculationController(ScheduledCalculationLauncher jobLauncher, SnapshotRunRepository snapshotRunRepository, RegulatoryMetricRepository metricRepository, CalculationAuditRepository auditRepository) {
        this.jobLauncher = jobLauncher;
        this.snapshotRunRepository = snapshotRunRepository;
        this.metricRepository = metricRepository;
        this.auditRepository = auditRepository;
    }

    @PostMapping("/calculate")
    public ResponseEntity<Map<String, Object>> triggerCalculation(@RequestBody CalculationRequest request) {
        log.info("Received manual calculation request: {}", request);
        try {
            LocalDate date = request.getSnapshotDate() != null ? request.getSnapshotDate() : LocalDate.now();
            CalculationType type = request.getCalculationType() != null ? request.getCalculationType() : CalculationType.MONTHLY;
            String initiatedBy = request.getInitiatedBy() != null ? request.getInitiatedBy() : "API";
            jobLauncher.launchCalculationJob(date, type, initiatedBy);

            Map<String, Object> response = new HashMap<>();
            response.put("status", "SUCCESS");
            response.put("message", "Calculation job launched successfully");
            response.put("snapshotDate", date);
            response.put("calculationType", type);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to launch calculation job", e);
            Map<String, Object> response = new HashMap<>();
            response.put("status", "ERROR");
            response.put("message", "Failed to launch calculation job: " + e.getMessage());
            return ResponseEntity.internalServerError().body(response);
        }
    }

    @GetMapping("/snapshots")
    public ResponseEntity<List<SnapshotRun>> getSnapshots() {
        return ResponseEntity.ok(snapshotRunRepository.findAll());
    }

    @GetMapping("/snapshots/{snapshotId}")
    public ResponseEntity<SnapshotRun> getSnapshot(@PathVariable int snapshotId) {
        return snapshotRunRepository.findById(snapshotId).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/snapshots/{snapshotId}/metrics")
    public ResponseEntity<List<RegulatoryMetric>> getMetrics(@PathVariable int snapshotId) {
        return ResponseEntity.ok(metricRepository.findBySnapshotId(snapshotId));
    }

    @GetMapping("/snapshots/{snapshotId}/audit")
    public ResponseEntity<List<CalculationAudit>> getAudit(@PathVariable int snapshotId) {
        return ResponseEntity.ok(auditRepository.findBySnapshotIdOrderByExecutedAtAsc(snapshotId));
    }

    @GetMapping("/metrics/{metricCode}/history")
    public ResponseEntity<List<RegulatoryMetric>> getMetricHistory(@PathVariable String metricCode,
                                                                   @RequestParam(defaultValue = "20") int limit) {
        List<RegulatoryMetric> metrics = metricRepository.findByMetricCodeOrderBySnapshotIdDesc(metricCode)
                .stream().limit(limit).toList();
        return ResponseEntity.ok(metrics);
    }

    public static class CalculationRequest {
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate snapshotDate;
        private CalculationType calculationType;
        private String initiatedBy;

        public LocalDate getSnapshotDate() { return snapshotDate; }
        public void setSnapshotDate(LocalDate snapshotDate) { this.snapshotDate = snapshotDate; }
        public CalculationType getCalculationType() { return calculationType; }
        public void setCalculationType(CalculationType calculationType) { this.calculationType = calculationType; }
        public String getInitiatedBy() { return initiatedBy; }
        public void setInitiatedBy(String initiatedBy) { this.initiatedBy = initiatedBy; }
    }
}
