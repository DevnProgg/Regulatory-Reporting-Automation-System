package com.wisetech.rras.calculationengine.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wisetech.rras.calculationengine.domain.LoanExposureSnapshot;
import com.wisetech.rras.calculationengine.domain.MetricComponent;
import com.wisetech.rras.calculationengine.domain.RegulatoryMetric;
import com.wisetech.rras.calculationengine.enums.CustomerCategory;
import com.wisetech.rras.calculationengine.repository.CalculationAuditRepository;
import com.wisetech.rras.calculationengine.repository.LoanExposureSnapshotRepository;
import com.wisetech.rras.calculationengine.repository.MetricComponentRepository;
import com.wisetech.rras.calculationengine.repository.RegulatoryMetricRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RWACalculationServiceTest {

    @Mock LoanExposureSnapshotRepository loanRepository;
    @Mock MetricComponentRepository metricComponentRepository;
    @Mock RegulatoryMetricRepository regulatoryMetricRepository;
    @Mock CalculationAuditRepository auditRepository;

    RWACalculationService service;

    @BeforeEach
    void setUp() {
        service = new RWACalculationService(loanRepository, metricComponentRepository, regulatoryMetricRepository,
                auditRepository, new ObjectMapper());
        ReflectionTestUtils.setField(service, "retailMortgageRW", new BigDecimal("35.0"));
        ReflectionTestUtils.setField(service, "retailOtherRW", new BigDecimal("75.0"));
        ReflectionTestUtils.setField(service, "corporateRW", new BigDecimal("100.0"));
        ReflectionTestUtils.setField(service, "sovereignRW", new BigDecimal("0.0"));
        ReflectionTestUtils.setField(service, "bankRW", new BigDecimal("20.0"));
    }

    @Test
    void appliesLesothoSovereignAndMortgageAndSmeRules() {
        LoanExposureSnapshot sovereign = LoanExposureSnapshot.builder()
                .snapshotId(1).loanId(1L).customerType(CustomerCategory.SOVEREIGN).country("Lesotho")
                .outstandingBalance(new BigDecimal("1000000")).build();
        LoanExposureSnapshot mortgageLowLtv = LoanExposureSnapshot.builder()
                .snapshotId(1).loanId(2L).customerType(CustomerCategory.RETAIL).productType("MORTGAGE")
                .loanPurpose("RESIDENTIAL").ltvRatio(new BigDecimal("0.70"))
                .outstandingBalance(new BigDecimal("500000")).build();
        LoanExposureSnapshot mortgageHighLtv = LoanExposureSnapshot.builder()
                .snapshotId(1).loanId(3L).customerType(CustomerCategory.RETAIL).productType("MORTGAGE")
                .loanPurpose("RESIDENTIAL").ltvRatio(new BigDecimal("0.95"))
                .outstandingBalance(new BigDecimal("500000")).build();
        LoanExposureSnapshot smeSmall = LoanExposureSnapshot.builder()
                .snapshotId(1).loanId(4L).customerType(CustomerCategory.SME)
                .outstandingBalance(new BigDecimal("2000000")).build(); // < 5m LSL => 75%

        when(loanRepository.findBySnapshotId(1)).thenReturn(List.of(sovereign, mortgageLowLtv, mortgageHighLtv, smeSmall));

        BigDecimal total = service.calculateRWA(1);

        ArgumentCaptor<MetricComponent> captor = ArgumentCaptor.forClass(MetricComponent.class);
        verify(metricComponentRepository, times(4)).save(captor.capture());
        List<MetricComponent> saved = captor.getAllValues();

        assertEquals(0, new BigDecimal("0.00").compareTo(saved.get(0).getRwaValue())); // sovereign 0%
        assertEquals(0, new BigDecimal("175000.00").compareTo(saved.get(1).getRwaValue())); // 500k * 35%
        assertEquals(0, new BigDecimal("250000.00").compareTo(saved.get(2).getRwaValue())); // 500k * 50% (CBL override)
        assertEquals(0, new BigDecimal("1500000.00").compareTo(saved.get(3).getRwaValue())); // 2m * 75%

        assertEquals(0, new BigDecimal("1925000.00").compareTo(total));
        verify(regulatoryMetricRepository).save(any(RegulatoryMetric.class));
        verify(auditRepository).save(any());
    }
}
