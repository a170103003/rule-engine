package com.mitac.rule_engine.interfaces.kafka.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO mirror of EntryCheckCompatResponse from screening module.
 * Covers both EntryCheck (入境) and ExitCheck (出境) since they share the same shape.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class EntryCheckCompatDto {

    @JsonProperty("rcode")
    private String rcode;

    @JsonProperty("result")
    private String result;

    @JsonProperty("txn")
    private String txn;

    @JsonProperty("applicantType")
    private String applicantType;

    @JsonProperty("chineseName")
    private String chineseName;

    @JsonProperty("firstReceiveNo")
    private String firstReceiveNo;

    @JsonProperty("mainlandIdNo")
    private String mainlandIdNo;

    @JsonProperty("overseaIdNo")
    private String overseaIdNo;

    @JsonProperty("passengerId")
    private String passengerId;

    @JsonProperty("personId")
    private String personId;

    @JsonProperty("residentIdNo")
    private String residentIdNo;

    public EntryCheckCompatDto() {}

    public String getRcode()              { return rcode; }
    public void setRcode(String v)        { this.rcode = v; }

    public String getResult()             { return result; }
    public void setResult(String v)       { this.result = v; }

    public String getTxn()                { return txn; }
    public void setTxn(String v)          { this.txn = v; }

    public String getApplicantType()      { return applicantType; }
    public void setApplicantType(String v){ this.applicantType = v; }

    public String getChineseName()        { return chineseName; }
    public void setChineseName(String v)  { this.chineseName = v; }

    public String getFirstReceiveNo()     { return firstReceiveNo; }
    public void setFirstReceiveNo(String v){ this.firstReceiveNo = v; }

    public String getMainlandIdNo()       { return mainlandIdNo; }
    public void setMainlandIdNo(String v) { this.mainlandIdNo = v; }

    public String getOverseaIdNo()        { return overseaIdNo; }
    public void setOverseaIdNo(String v)  { this.overseaIdNo = v; }

    public String getPassengerId()        { return passengerId; }
    public void setPassengerId(String v)  { this.passengerId = v; }

    public String getPersonId()           { return personId; }
    public void setPersonId(String v)     { this.personId = v; }

    public String getResidentIdNo()       { return residentIdNo; }
    public void setResidentIdNo(String v) { this.residentIdNo = v; }
}
