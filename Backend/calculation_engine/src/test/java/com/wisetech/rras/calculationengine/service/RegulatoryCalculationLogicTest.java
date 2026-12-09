package com.wisetech.rras.calculationengine.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wisetech.rras.calculationengine.domain.LoanExposureSnapshot;
import com.wisetech.rras.calculationengine.domain.RegulatoryMetric;
import com.wisetech.rras.calculationengine.enums.AssetClassification;
import com.wisetech.rras.calculationengine.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegulatoryCalculationLogicTest {

    @Mock LoanExposureSnapshotRepository loanRepository;
    @Mock MetricComponentRepository metricComponentRepository;
    @Mock RegulatoryMetricRepository metricRepository;
    @Mock CalculationAuditRepository auditRepository;
    @Mock JdbcTemplate jdbcTemplate;

    NPLCalculationService nplService;
    ECLCalculationService eclService;
    LCRCalculationService lcrService;

    @BeforeEach
    void setUp() {
        nplService = new NPLCalculationService(loanRepository, metricRepository, auditRepository, new ObjectMapper());
        eclService = new ECLCalculationService(loanRepository, metricComponentRepository, metricRepository, auditRepository, new ObjectMapper());
        ReflectionTestUtils.setField(eclService, "stage1MinProvision", new BigDecimal("1.0"));
        ReflectionTestUtils.setField(eclService, "stage2MinProvision", new BigDecimal("25.0"));
        ReflectionTestUtils.setField(eclService, "stage3MinProvision", new BigDecimal("100.0"));

        lcrService = new LCRCalculationService(metricRepository, auditRepository, jdbcTemplate, new ObjectMapper());
        ReflectionTestUtils.setField(lcrService, "minLCR", new BigDecimal("100.0"));
    }

    @Test
    void nplCountsSubstandardDoubtfulLossAndDpdOver90() {
        List<LoanExposureSnapshot> loans = List.of(
                LoanExposureSnapshot.builder().loanId(1L).outstandingBalance(new BigDecimal("1000")).daysPastDue(0).assetClass(AssetClassification.STANDARD).build(),
                LoanExposureSnapshot.builder().loanId(2L).outstandingBalance(new BigDecimal("2000")).daysPastDue(95).assetClass(AssetClassification.WATCH).build(), // DPD-based NPL
                LoanExposureSnapshot.builder().loanId(3L).outstandingBalance(new BigDecimal("3000")).daysPastDue(70).assetClass(AssetClassification.SUBSTANDARD).build(),
                LoanExposureSnapshot.builder().loanId(4L).outstandingBalance(new BigDecimal("4000")).daysPastDue(120).assetClass(AssetClassification.DOUBTFUL).build()
        );
        when(loanRepository.findBySnapshotId(7)).thenReturn(loans);

        Map<String, BigDecimal> result = nplService.calculateNPL(7);

        assertEquals(0, new BigDecimal("10000").compareTo(result.get("TOTAL_LOANS")));
        assertEquals(0, new BigDecimal("9000").compareTo(result.get("NPL_AMOUNT")));
        assertEquals(0, new BigDecimal("90.00").compareTo(result.get("NPL_RATIO")));
    }

    @Test
    void eclUsesMinimumProvisionFloorsByStage() {
        // Stage 1: 1% of 10000 = 100; Stage 2: 25% of 10000 = 2500; Stage 3: 100% of 10000 = 10000
        List<LoanExposureSnapshot> loans = List.of(
                LoanExposureSnapshot.builder().snapshotId(5).loanId(1L).outstandingBalance(new BigDecimal("10000")).daysPastDue(0).assetClass(AssetClassification.STANDARD).pdValue(new BigDecimal("0.001")).lgdValue(new BigDecimal("0.1")).build(),
                LoanExposureSnapshot.builder().snapshotId(5).loanId(2L).outstandingBalance(new BigDecimal("10000")).daysPastDue(45).assetClass(AssetClassification.WATCH).pdValue(new BigDecimal("0.01")).lgdValue(new BigDecimal("0.1")).build(),
                LoanExposureSnapshot.builder().snapshotId(5).loanId(3L).outstandingBalance(new BigDecimal("10000")).daysPastDue(120).assetClass(AssetClassification.LOSS).pdValue(new BigDecimal("0.01")).lgdValue(new BigDecimal("0.1")).build()
        );
        when(loanRepository.findBySnapshotId(5)).thenReturn(loans);
        when(metricComponentRepository.findById(any())).thenReturn(Optional.empty());
        when(metricRepository.findBySnapshotIdAndMetricCode(5, "NPL_AMOUNT")).thenReturn(Optional.of(RegulatoryMetric.builder().value(new BigDecimal("20000")).build()));

        BigDecimal total = eclService.calculateECL(5);

        assertEquals(0, new BigDecimal("12600.00").compareTo(total)); // 100 + 2500 + 10000
        ArgumentCaptor<RegulatoryMetric> captor = ArgumentCaptor.forClass(RegulatoryMetric.class);
        verify(metricRepository, atLeastOnce()).save(captor.capture());
        RegulatoryMetric coverage = captor.getAllValues().stream().filter(m -> "NPL_COVERAGE_RATIO".equals(m.getMetricCode())).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("63.00").compareTo(coverage.getValue()));
    }

    @Test
    void lcrCapsInflowsAt75PercentOfOutflows() {
        when(jdbcTemplate.queryForObject(contains("FROM cbs.liquidity_assets"), eq(BigDecimal.class), any())).thenReturn(new BigDecimal("1000"));
        when(jdbcTemplate.queryForObject(contains("flow_type = 'OUTFLOW'"), eq(BigDecimal.class), any(), any(), any()))
                .thenReturn(new BigDecimal("1000"));
        when(jdbcTemplate.queryForObject(contains("flow_type = 'INFLOW'"), eq(BigDecimal.class), any(), any(), any()))
                .thenReturn(new BigDecimal("900")); // capped to 750

        Map<String, BigDecimal> result = lcrService.calculateLCR(9, LocalDate.of(2026, 1, 1));

        assertEquals(0, new BigDecimal("250.00").compareTo(result.get("NET_OUTFLOWS"))); // 1000 - 750
        assertEquals(0, new BigDecimal("400.00").compareTo(result.get("LCR"))); // 1000/250*100
        assertEquals(0, BigDecimal.ONE.compareTo(result.get("COMPLIANT")));
    }
}
