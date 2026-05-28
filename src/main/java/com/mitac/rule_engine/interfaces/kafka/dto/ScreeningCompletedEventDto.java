package com.mitac.rule_engine.interfaces.kafka.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/**
 * DTO mirror of ScreeningCompletedEvent published by the screening module to
 * topic {@code apnr.screening.complete.iapi}.
 *
 * <p>Three JSON variants are handled via the {@code immigrationType} discriminator:
 * <ul>
 *   <li>{@code "1"} – 入境 (inbound): entryOrExitResponse + accurateMatchResponse populated</li>
 *   <li>{@code "5"} – 出境 (outbound): entryOrExitResponse + accMatchOutResponse + fzMatchOutResponse populated</li>
 *   <li>{@code "3"} – 過境 (transit): treated like outbound with transit flag</li>
 * </ul>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ScreeningCompletedEventDto {

    @JsonProperty("eventId")
    private String eventId;

    @JsonProperty("flightNo")
    private String flightNo;

    @JsonProperty("flightDate")
    private String flightDate;

    @JsonProperty("departAirport")
    private String departAirport;

    @JsonProperty("arriveAirport")
    private String arriveAirport;

    @JsonProperty("departTime")
    private String departTime;

    @JsonProperty("arriveTime")
    private String arriveTime;

    @JsonProperty("abo")
    private String abo;

    @JsonProperty("mainDocNo")
    private String mainDocNo;

    @JsonProperty("immigrationType")
    private String immigrationType;

    @JsonProperty("status")
    private String status;

    @JsonProperty("txn")
    private String txn;

    /** entryOrExitResponse covers both EntryCheckResp (入境) and ExitCheckResp (出境). */
    @JsonProperty("entryOrExitResponse")
    private EntryCheckCompatDto entryOrExitResponse;

    /** accurateMatchResponse – used for 入境 精準比對. */
    @JsonProperty("accurateMatchResponse")
    private AccurateMatchCompatDto accurateMatchResponse;

    /** accMatchOutResponse – used for 出境 精準比對. */
    @JsonProperty("accMatchOutResponse")
    private AccurateMatchCompatDto accMatchOutResponse;

    /** fzMatchOutResponse – used for 出境 模糊比對. */
    @JsonProperty("fzMatchOutResponse")
    private AccurateMatchCompatDto fzMatchOutResponse;

    @JsonProperty("errorMessage")
    private String errorMessage;

    @JsonProperty("whiteListHit")
    private boolean whiteListHit;

    @JsonProperty("whiteListSerialNo")
    private String whiteListSerialNo;

    @JsonProperty("blackListHit")
    private boolean blackListHit;

    @JsonProperty("blackListSerialNo")
    private String blackListSerialNo;

    @JsonProperty("completedAt")
    private LocalDateTime completedAt;

    /**
     * PAXLST 封包信封參考值，由 screening 傳遞而來。
     * paxlstGroupRef       → 回寫 CUSRES UNE 第 2 欄（UNG group control reference）
     * paxlstInterchangeRef → 回寫 CUSRES UNZ 第 2 欄（UNB interchange control reference）
     * 對齊 OnewayServEDI NonGroup.UNEreply() / UNZreply() 邏輯；
     * 若為 null 則 fallback 使用 txn。
     */
    @JsonProperty("paxlstGroupRef")
    private String paxlstGroupRef;

    @JsonProperty("paxlstInterchangeRef")
    private String paxlstInterchangeRef;

    public ScreeningCompletedEventDto() {}

    // ---- getters & setters ----

    public String getEventId()                         { return eventId; }
    public void setEventId(String v)                   { this.eventId = v; }

    public String getFlightNo()                        { return flightNo; }
    public void setFlightNo(String v)                  { this.flightNo = v; }

    public String getFlightDate()                      { return flightDate; }
    public void setFlightDate(String v)                { this.flightDate = v; }

    public String getDepartAirport()                   { return departAirport; }
    public void setDepartAirport(String v)             { this.departAirport = v; }

    public String getArriveAirport()                   { return arriveAirport; }
    public void setArriveAirport(String v)             { this.arriveAirport = v; }

    public String getDepartTime()                      { return departTime; }
    public void setDepartTime(String v)                { this.departTime = v; }

    public String getArriveTime()                      { return arriveTime; }
    public void setArriveTime(String v)                { this.arriveTime = v; }

    public String getAbo()                             { return abo; }
    public void setAbo(String v)                       { this.abo = v; }

    public String getMainDocNo()                       { return mainDocNo; }
    public void setMainDocNo(String v)                 { this.mainDocNo = v; }

    public String getImmigrationType()                 { return immigrationType; }
    public void setImmigrationType(String v)           { this.immigrationType = v; }

    public String getStatus()                          { return status; }
    public void setStatus(String v)                    { this.status = v; }

    public String getTxn()                             { return txn; }
    public void setTxn(String v)                       { this.txn = v; }

    public EntryCheckCompatDto getEntryOrExitResponse()            { return entryOrExitResponse; }
    public void setEntryOrExitResponse(EntryCheckCompatDto v)      { this.entryOrExitResponse = v; }

    public AccurateMatchCompatDto getAccurateMatchResponse()       { return accurateMatchResponse; }
    public void setAccurateMatchResponse(AccurateMatchCompatDto v) { this.accurateMatchResponse = v; }

    public AccurateMatchCompatDto getAccMatchOutResponse()         { return accMatchOutResponse; }
    public void setAccMatchOutResponse(AccurateMatchCompatDto v)   { this.accMatchOutResponse = v; }

    public AccurateMatchCompatDto getFzMatchOutResponse()          { return fzMatchOutResponse; }
    public void setFzMatchOutResponse(AccurateMatchCompatDto v)    { this.fzMatchOutResponse = v; }

    public String getErrorMessage()                    { return errorMessage; }
    public void setErrorMessage(String v)              { this.errorMessage = v; }

    public boolean isWhiteListHit()                    { return whiteListHit; }
    public void setWhiteListHit(boolean v)             { this.whiteListHit = v; }

    public String getWhiteListSerialNo()               { return whiteListSerialNo; }
    public void setWhiteListSerialNo(String v)         { this.whiteListSerialNo = v; }

    public boolean isBlackListHit()                    { return blackListHit; }
    public void setBlackListHit(boolean v)             { this.blackListHit = v; }

    public String getBlackListSerialNo()               { return blackListSerialNo; }
    public void setBlackListSerialNo(String v)         { this.blackListSerialNo = v; }

    public LocalDateTime getCompletedAt()              { return completedAt; }
    public void setCompletedAt(LocalDateTime v)        { this.completedAt = v; }

    public String getPaxlstGroupRef()                  { return paxlstGroupRef; }
    public void setPaxlstGroupRef(String v)            { this.paxlstGroupRef = v; }

    public String getPaxlstInterchangeRef()            { return paxlstInterchangeRef; }
    public void setPaxlstInterchangeRef(String v)      { this.paxlstInterchangeRef = v; }

    @Override
    public String toString() {
        return "ScreeningCompletedEventDto{eventId='" + eventId + "', flightNo='" + flightNo
                + "', immigrationType='" + immigrationType + "', mainDocNo='" + mainDocNo
                + "', status='" + status + "'}";
    }
}
