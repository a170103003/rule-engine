package com.mitac.rule_engine.interfaces.kafka.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO mirror of RestrainCompatResponse from screening module.
 * Variables / types intentionally identical to OnewayServEDI RestrainResp.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RestrainCompatDto {

    @JsonProperty("birthDate")
    private String birthDate;

    @JsonProperty("ctrlMark")
    private String ctrlMark;

    @JsonProperty("deal")
    private String deal;

    @JsonProperty("dealChinese")
    private String dealChinese;

    @JsonProperty("fileType")
    private String fileType;

    @JsonProperty("foreignPassportNo")
    private String foreignPassportNo;

    @JsonProperty("gender")
    private String gender;

    @JsonProperty("nation")
    private Integer nation;

    @JsonProperty("passportNo")
    private String passportNo;

    @JsonProperty("permitNo")
    private String permitNo;

    @JsonProperty("personId")
    private String personId;

    @JsonProperty("serialNo")
    private Long serialNo;

    @JsonProperty("tableId")
    private String tableId;

    @JsonProperty("cName")
    private String cName;

    @JsonProperty("eName")
    private String eName;

    public RestrainCompatDto() {}

    public String getBirthDate()        { return birthDate; }
    public void setBirthDate(String v)  { this.birthDate = v; }

    public String getCtrlMark()         { return ctrlMark; }
    public void setCtrlMark(String v)   { this.ctrlMark = v; }

    public String getDeal()             { return deal; }
    public void setDeal(String v)       { this.deal = v; }

    public String getDealChinese()      { return dealChinese; }
    public void setDealChinese(String v){ this.dealChinese = v; }

    public String getFileType()         { return fileType; }
    public void setFileType(String v)   { this.fileType = v; }

    public String getForeignPassportNo()       { return foreignPassportNo; }
    public void setForeignPassportNo(String v) { this.foreignPassportNo = v; }

    public String getGender()           { return gender; }
    public void setGender(String v)     { this.gender = v; }

    public Integer getNation()          { return nation; }
    public void setNation(Integer v)    { this.nation = v; }

    public String getPassportNo()       { return passportNo; }
    public void setPassportNo(String v) { this.passportNo = v; }

    public String getPermitNo()         { return permitNo; }
    public void setPermitNo(String v)   { this.permitNo = v; }

    public String getPersonId()         { return personId; }
    public void setPersonId(String v)   { this.personId = v; }

    public Long getSerialNo()           { return serialNo; }
    public void setSerialNo(Long v)     { this.serialNo = v; }

    public String getTableId()          { return tableId; }
    public void setTableId(String v)    { this.tableId = v; }

    public String getCName()            { return cName; }
    public void setCName(String v)      { this.cName = v; }

    public String getEName()            { return eName; }
    public void setEName(String v)      { this.eName = v; }
}
