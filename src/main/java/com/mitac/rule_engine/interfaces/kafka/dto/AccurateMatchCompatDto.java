package com.mitac.rule_engine.interfaces.kafka.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * DTO mirror of AccurateMatchCompatResponse from screening module.
 * Used for accurateMatchResponse, accMatchOutResponse, fzMatchOutResponse fields.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AccurateMatchCompatDto {

    @JsonProperty("rcode")
    private String rcode;

    @JsonProperty("result")
    private String result;

    @JsonProperty("txn")
    private String txn;

    @JsonProperty("restrains")
    private List<RestrainCompatDto> restrains;

    public AccurateMatchCompatDto() {}

    public String getRcode()                  { return rcode; }
    public void setRcode(String v)            { this.rcode = v; }

    public String getResult()                 { return result; }
    public void setResult(String v)           { this.result = v; }

    public String getTxn()                    { return txn; }
    public void setTxn(String v)              { this.txn = v; }

    public List<RestrainCompatDto> getRestrains()          { return restrains; }
    public void setRestrains(List<RestrainCompatDto> v)    { this.restrains = v; }
}
