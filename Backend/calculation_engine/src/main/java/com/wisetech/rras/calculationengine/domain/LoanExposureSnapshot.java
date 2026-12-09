package com.wisetech.rras.calculationengine.domain;

import com.wisetech.rras.calculationengine.enums.AssetClassification;
import com.wisetech.rras.calculationengine.enums.CustomerCategory;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "loan_exposures_snapshot", schema = "snapshots")
@IdClass(LoanExposureSnapshotId.class)
public class LoanExposureSnapshot {
    @Id @Column(name = "snapshot_id") private int snapshotId;
    @Id @Column(name = "loan_id") private Long loanId;
    @Column(name = "customer_id") private Long customerId;
    @Enumerated(EnumType.STRING) @Column(name = "customer_type") private CustomerCategory customerType;
    @Column(name = "country") private String country;
    @Column(name = "country_risk_rating") private Integer countryRiskRating;
    @Column(name = "internal_rating") private String internalRating;
    @Column(name = "pd_value") private BigDecimal pdValue;
    @Column(name = "lgd_value") private BigDecimal lgdValue;
    @Column(name = "is_financial_inst") private Boolean isFinancialInstitution;
    @Column(name = "is_public_sector") private Boolean isPublicSector;
    @Column(name = "principal_amount") private BigDecimal principalAmount;
    @Column(name = "outstanding_balance") private BigDecimal outstandingBalance;
    @Column(name = "collateral_value") private BigDecimal collateralValue;
    @Column(name = "collateral_type") private String collateralType;
    @Column(name = "product_type") private String productType;
    @Column(name = "loan_purpose") private String loanPurpose;
    @Column(name = "ltv_ratio") private BigDecimal ltvRatio;
    @Column(name = "days_past_due") private Integer daysPastDue;
    @Enumerated(EnumType.STRING) @Column(name = "asset_class") private AssetClassification assetClass;
    @Column(name = "stage") private Integer stage;
    @Column(name = "is_restructured") private Boolean isRestructured;
    @Column(name = "is_forborne") private Boolean isForborne;
    @Column(name = "maturity_date") private LocalDate maturityDate;
    @Column(name = "remaining_term_months") private Integer remainingTermMonths;
    @Column(name = "currency") private String currency;

    public LoanExposureSnapshot() {}
    public static Builder builder(){ return new Builder(); }
    public static class Builder {
        private final LoanExposureSnapshot o = new LoanExposureSnapshot();
        public Builder snapshotId(int v){o.snapshotId=v; return this;}
        public Builder loanId(Long v){o.loanId=v; return this;}
        public Builder customerId(Long v){o.customerId=v; return this;}
        public Builder customerType(CustomerCategory v){o.customerType=v; return this;}
        public Builder country(String v){o.country=v; return this;}
        public Builder countryRiskRating(Integer v){o.countryRiskRating=v; return this;}
        public Builder internalRating(String v){o.internalRating=v; return this;}
        public Builder pdValue(BigDecimal v){o.pdValue=v; return this;}
        public Builder lgdValue(BigDecimal v){o.lgdValue=v; return this;}
        public Builder isFinancialInstitution(Boolean v){o.isFinancialInstitution=v; return this;}
        public Builder isPublicSector(Boolean v){o.isPublicSector=v; return this;}
        public Builder principalAmount(BigDecimal v){o.principalAmount=v; return this;}
        public Builder outstandingBalance(BigDecimal v){o.outstandingBalance=v; return this;}
        public Builder collateralValue(BigDecimal v){o.collateralValue=v; return this;}
        public Builder collateralType(String v){o.collateralType=v; return this;}
        public Builder productType(String v){o.productType=v; return this;}
        public Builder loanPurpose(String v){o.loanPurpose=v; return this;}
        public Builder ltvRatio(BigDecimal v){o.ltvRatio=v; return this;}
        public Builder daysPastDue(Integer v){o.daysPastDue=v; return this;}
        public Builder assetClass(AssetClassification v){o.assetClass=v; return this;}
        public Builder stage(Integer v){o.stage=v; return this;}
        public Builder isRestructured(Boolean v){o.isRestructured=v; return this;}
        public Builder isForborne(Boolean v){o.isForborne=v; return this;}
        public Builder maturityDate(LocalDate v){o.maturityDate=v; return this;}
        public Builder remainingTermMonths(Integer v){o.remainingTermMonths=v; return this;}
        public Builder currency(String v){o.currency=v; return this;}
        public LoanExposureSnapshot build(){ return o; }
    }

    public int getSnapshotId(){return snapshotId;} public void setSnapshotId(int v){this.snapshotId=v;}
    public Long getLoanId(){return loanId;} public void setLoanId(Long v){this.loanId=v;}
    public Long getCustomerId(){return customerId;} public void setCustomerId(Long v){this.customerId=v;}
    public CustomerCategory getCustomerType(){return customerType;} public void setCustomerType(CustomerCategory v){this.customerType=v;}
    public String getCountry(){return country;} public void setCountry(String v){this.country=v;}
    public Integer getCountryRiskRating(){return countryRiskRating;} public void setCountryRiskRating(Integer v){this.countryRiskRating=v;}
    public String getInternalRating(){return internalRating;} public void setInternalRating(String v){this.internalRating=v;}
    public BigDecimal getPdValue(){return pdValue;} public void setPdValue(BigDecimal v){this.pdValue=v;}
    public BigDecimal getLgdValue(){return lgdValue;} public void setLgdValue(BigDecimal v){this.lgdValue=v;}
    public Boolean getIsFinancialInstitution(){return isFinancialInstitution;} public void setIsFinancialInstitution(Boolean v){this.isFinancialInstitution=v;}
    public Boolean getIsPublicSector(){return isPublicSector;} public void setIsPublicSector(Boolean v){this.isPublicSector=v;}
    public BigDecimal getPrincipalAmount(){return principalAmount;} public void setPrincipalAmount(BigDecimal v){this.principalAmount=v;}
    public BigDecimal getOutstandingBalance(){return outstandingBalance;} public void setOutstandingBalance(BigDecimal v){this.outstandingBalance=v;}
    public BigDecimal getCollateralValue(){return collateralValue;} public void setCollateralValue(BigDecimal v){this.collateralValue=v;}
    public String getCollateralType(){return collateralType;} public void setCollateralType(String v){this.collateralType=v;}
    public String getProductType(){return productType;} public void setProductType(String v){this.productType=v;}
    public String getLoanPurpose(){return loanPurpose;} public void setLoanPurpose(String v){this.loanPurpose=v;}
    public BigDecimal getLtvRatio(){return ltvRatio;} public void setLtvRatio(BigDecimal v){this.ltvRatio=v;}
    public Integer getDaysPastDue(){return daysPastDue;} public void setDaysPastDue(Integer v){this.daysPastDue=v;}
    public AssetClassification getAssetClass(){return assetClass;} public void setAssetClass(AssetClassification v){this.assetClass=v;}
    public Integer getStage(){return stage;} public void setStage(Integer v){this.stage=v;}
    public Boolean getIsRestructured(){return isRestructured;} public void setIsRestructured(Boolean v){this.isRestructured=v;}
    public Boolean getIsForborne(){return isForborne;} public void setIsForborne(Boolean v){this.isForborne=v;}
    public LocalDate getMaturityDate(){return maturityDate;} public void setMaturityDate(LocalDate v){this.maturityDate=v;}
    public Integer getRemainingTermMonths(){return remainingTermMonths;} public void setRemainingTermMonths(Integer v){this.remainingTermMonths=v;}
    public String getCurrency(){return currency;} public void setCurrency(String v){this.currency=v;}
}
