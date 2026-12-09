package com.wisetech.rras.controller;

import com.wisetech.rras.enums.CalculationType;
import com.wisetech.rras.model.metrics.RegulatoryMetric;
import com.wisetech.rras.model.snapshot.SnapshotRun;
import com.wisetech.rras.repository.RegulatoryMetricRepository;
import com.wisetech.rras.repository.SnapshotRepository;
import com.wisetech.rras.service.SnapshotService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/regulatory")
@CrossOrigin
public class SnapshotsController {

    private static final Logger log = LoggerFactory.getLogger(SnapshotsController.class);

    private final SnapshotRepository snapshotRunRepository;
    private final RegulatoryMetricRepository metricRepository;
    private final SnapshotService snapshotService;
    private final RestClient.Builder restClientBuilder;

    @Value("${app.calculation-engine-url:http://localhost:8081}")
    private String calculationEngineUrl;

    public SnapshotsController(SnapshotRepository snapshotRunRepository, RegulatoryMetricRepository metricRepository, SnapshotService snapshotService, RestClient.Builder restClientBuilder) {
        this.snapshotRunRepository = snapshotRunRepository;
        this.metricRepository = metricRepository;
        this.snapshotService = snapshotService;
        this.restClientBuilder = restClientBuilder;
    }

    @GetMapping("/snapshot/{snapshotId}")
    public ResponseEntity<SnapshotRun> getSnapshotStatus(@PathVariable int snapshotId) {
        return snapshotRunRepository.findById(snapshotId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/snapshots")
    public ResponseEntity<List<SnapshotRun>> getSnapshots(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        List<SnapshotRun> snapshots = snapshotRunRepository.findAll();
        if (date != null) {
            snapshots = snapshots.stream().filter(s -> date.equals(s.getSnapshotDate())).toList();
        }
        snapshots = snapshots.stream()
                .sorted((a, b) -> Integer.compare(b.getSnapshotId(), a.getSnapshotId()))
                .toList();
        return ResponseEntity.ok(snapshots);
    }

    @GetMapping("/snapshot/{snapshotId}/metrics")
    public ResponseEntity<List<RegulatoryMetric>> getSnapshotMetrics(@PathVariable int snapshotId) {
        return ResponseEntity.ok(metricRepository.findBySnapshotId(snapshotId));
    }

    @GetMapping("/metrics/{metricCode}/history")
    public ResponseEntity<List<RegulatoryMetric>> getMetricHistory(
            @PathVariable String metricCode,
            @RequestParam(required = false, defaultValue = "20") int limit) {
        List<RegulatoryMetric> metrics = metricRepository
                .findByMetricCodeOrderBySnapshotIdDesc(metricCode)
                .stream().limit(limit).toList();
        return ResponseEntity.ok(metrics);
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        List<SnapshotRun> snapshots = snapshotRunRepository.findAll();
        if (snapshots.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                    "message", "No snapshots available",
                    "metrics", Map.of()
            ));
        }

        SnapshotRun latest = snapshots.stream()
                .max((a, b) -> Integer.compare(a.getSnapshotId(), b.getSnapshotId()))
                .orElseThrow();

        List<RegulatoryMetric> metrics = metricRepository.findBySnapshotId(latest.getSnapshotId());

        Map<String, Object> dashboard = new HashMap<>();
        dashboard.put("snapshotId", latest.getSnapshotId());
        dashboard.put("snapshotDate", latest.getSnapshotDate());
        dashboard.put("calculationType", latest.getCalculationType());
        dashboard.put("status", latest.getStatus());
        dashboard.put("createdAt", latest.getCreatedAt());
        dashboard.put("calculatedAt", latest.getCalculatedAt());

        Map<String, Object> metricMap = new HashMap<>();
        for (RegulatoryMetric metric : metrics) {
            metricMap.put(metric.getMetricCode(), Map.of(
                    "value", metric.getValue() != null ? metric.getValue() : BigDecimal.ZERO,
                    "unit", metric.getUnit() == null ? "" : metric.getUnit()
            ));
        }
        dashboard.put("metrics", metricMap);
        dashboard.put("snapshotCount", snapshots.size());
        return ResponseEntity.ok(dashboard);
    }

    @PostMapping("/snapshot/{snapshotId}/approve")
    public ResponseEntity<SnapshotRun> approve(@PathVariable int snapshotId) {
        return ResponseEntity.ok(snapshotService.approve(snapshotId));
    }

    /**
     * Proxy trigger to calculation engine so the frontend has one API.
     */
    @PostMapping("/calculate")
    public ResponseEntity<?> triggerCalculation(@RequestBody CalculationRequest request) {
        try {
            Object response = restClientBuilder.build()
                    .post()
                    .uri(calculationEngineUrl + "/api/engine/calculate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(Object.class);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Failed to trigger calculation engine", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "ERROR",
                    "message", "Could not reach calculation engine: " + e.getMessage()
            ));
        }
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
