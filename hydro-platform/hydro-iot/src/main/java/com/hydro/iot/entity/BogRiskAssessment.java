package com.hydro.iot.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * BOG 风险评估历史记录实体
 */
@TableName("bog_risk_assessment")
public class BogRiskAssessment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long tankId;
    private String tankNo;
    private BigDecimal pressure;
    private BigDecimal temperature;
    private BigDecimal liquidLevel;
    private BigDecimal bogRate;
    private BigDecimal h2Concentration;
    private String riskLevel;
    private BigDecimal riskScore;
    private String suggestion;
    private Integer alarmTriggered;
    private LocalDateTime assessmentTime;
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public Long getTankId() { return tankId; }
    public void setTankId(Long tankId) { this.tankId = tankId; }
    public String getTankNo() { return tankNo; }
    public void setTankNo(String tankNo) { this.tankNo = tankNo; }
    public BigDecimal getPressure() { return pressure; }
    public void setPressure(BigDecimal pressure) { this.pressure = pressure; }
    public BigDecimal getTemperature() { return temperature; }
    public void setTemperature(BigDecimal temperature) { this.temperature = temperature; }
    public BigDecimal getLiquidLevel() { return liquidLevel; }
    public void setLiquidLevel(BigDecimal liquidLevel) { this.liquidLevel = liquidLevel; }
    public BigDecimal getBogRate() { return bogRate; }
    public void setBogRate(BigDecimal bogRate) { this.bogRate = bogRate; }
    public BigDecimal getH2Concentration() { return h2Concentration; }
    public void setH2Concentration(BigDecimal h2Concentration) { this.h2Concentration = h2Concentration; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public BigDecimal getRiskScore() { return riskScore; }
    public void setRiskScore(BigDecimal riskScore) { this.riskScore = riskScore; }
    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }
    public Integer getAlarmTriggered() { return alarmTriggered; }
    public void setAlarmTriggered(Integer alarmTriggered) { this.alarmTriggered = alarmTriggered; }
    public LocalDateTime getAssessmentTime() { return assessmentTime; }
    public void setAssessmentTime(LocalDateTime assessmentTime) { this.assessmentTime = assessmentTime; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
