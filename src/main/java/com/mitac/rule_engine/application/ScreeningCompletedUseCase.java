package com.mitac.rule_engine.application;

import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.InRestraint;
import com.mitac.rule_engine.domain.model.Restraint;
import com.mitac.rule_engine.domain.model.ReplyMessageBuildOptions;
import com.mitac.rule_engine.domain.port.AppCusresPort;
import com.mitac.rule_engine.domain.service.InServiceDecisionDomainService;
import com.mitac.rule_engine.domain.service.OutServiceDecisionDomainService;
import com.mitac.rule_engine.domain.service.ReplyMessageComposer;
import com.mitac.rule_engine.interfaces.kafka.dto.AccurateMatchCompatDto;
import com.mitac.rule_engine.interfaces.kafka.dto.EntryCheckCompatDto;
import com.mitac.rule_engine.interfaces.kafka.dto.RestrainCompatDto;
import com.mitac.rule_engine.interfaces.kafka.dto.ScreeningCompletedEventDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Application-layer use case that processes a {@link ScreeningCompletedEventDto} received
 * from the Kafka topic {@code apnr.screening.complete.iapi}.
 *
 * <p><b>APPRule migration:</b> the ERC decision logic previously in APPRule's
 * {@code InServiceDecisionEngine} / {@code OutServiceDecisionEngine} is now hosted in
 * {@link InServiceDecisionDomainService} and {@link OutServiceDecisionDomainService}
 * under the DDD domain layer.  This use case bridges the incoming Kafka event DTO to
 * those pure domain services and then persists the resulting AppCUSRES row.
 *
 * <p><b>Three JSON variants</b> dispatched by {@code immigrationType}:
 * <ol>
 *   <li>{@code "1"} – 入境 (inbound): routes to {@link InServiceDecisionDomainService}</li>
 *   <li>{@code "5"} – 出境 (outbound): routes to {@link OutServiceDecisionDomainService}</li>
 *   <li>{@code "3"} – 過境 (transit): routes to {@link OutServiceDecisionDomainService}
 *       with {@code transit=true}</li>
 * </ol>
 *
 * <p><b>AppCUSRES insert</b> mirrors {@code OnewayServEDI AppDaoImpl.insertAppCusres()}:
 * columns CusresId / PaxlstId / ReplyMessage / CreateDate are identical.
 */
@Service
public class ScreeningCompletedUseCase {

    private static final Logger log = LoggerFactory.getLogger(ScreeningCompletedUseCase.class);

    /** immigrationType: 入境 */
    private static final String INBOUND  = "1";
    /** immigrationType: 出境 */
    private static final String OUTBOUND = "5";
    /** immigrationType: 過境 */
    private static final String TRANSIT  = "3";

    private final InServiceDecisionDomainService  inServiceDomainService;
    private final OutServiceDecisionDomainService outServiceDomainService;
    private final ReplyMessageComposer            replyMessageComposer;
    private final AppCusresPort                   appCusresPort;

    @Value("${rule.engine.enable2z:true}")
    private boolean enable2z;

    public ScreeningCompletedUseCase(InServiceDecisionDomainService inServiceDomainService,
                                     OutServiceDecisionDomainService outServiceDomainService,
                                     ReplyMessageComposer replyMessageComposer,
                                     AppCusresPort appCusresPort) {
        this.inServiceDomainService  = inServiceDomainService;
        this.outServiceDomainService = outServiceDomainService;
        this.replyMessageComposer    = replyMessageComposer;
        this.appCusresPort           = appCusresPort;
    }

    // -------------------------------------------------------------------------
    // Main entry point
    // -------------------------------------------------------------------------

    /**
     * Handle one screening-completed event.
     *
     * <p>Flow:
     * <ol>
     *   <li>Dispatch to the appropriate domain service based on immigrationType.</li>
     *   <li>Build the CUSRES ReplyMessage via ReplyMessageComposer.</li>
     *   <li>Insert into AppCUSRES via AppCusresPort (same SQL as OnewayServEDI).</li>
     * </ol>
     */
    public void handle(ScreeningCompletedEventDto event) {
        if (event == null) {
            log.warn("ScreeningCompletedUseCase.handle: received null event, skipped");
            return;
        }
        log.info("ScreeningCompletedUseCase.handle: event={}", event);

        try {
            AppCusresPreview preview = preview(event);
            persistAppCusres(preview);
        } catch (Exception e) {
            log.error("ScreeningCompletedUseCase.handle: error processing event={}, cause={}",
                    event, e.getMessage(), e);
            // Non-fatal: log and continue; Kafka offset will be committed so we don't reprocess
        }
    }

    /**
     * Build the same AppCUSRES payload that Kafka handling would persist, but without writing to DB.
     */
    public AppCusresPreview preview(ScreeningCompletedEventDto event) {
        if (event == null) {
            throw new IllegalArgumentException("event must not be null");
        }
        ErcDecision decision = evaluate(event);
        log.info("ScreeningCompletedUseCase.preview: eventId={} flightNo={} immigrationType={} txn={} handled={} erc={} msgCode={} exception={}",
                event.getEventId(), event.getFlightNo(), event.getImmigrationType(), event.getTxn(),
                decision.handled(), decision.erc(), decision.msgCode(), decision.exception());
        String replyMessage = buildReplyMessage(event, decision);
        AppCusresPreview preview = buildAppCusresPreview(event, replyMessage);
        log.info("ScreeningCompletedUseCase.preview: cusresId={} paxlstId={} replyLength={}",
                preview.cusresId(), preview.paxlstId(), preview.replyMessage() == null ? 0 : preview.replyMessage().length());
        return preview;
    }

    // -------------------------------------------------------------------------
    // Step 1: ERC decision — APPRule migration (InService / OutService)
    // -------------------------------------------------------------------------

    private ErcDecision evaluate(ScreeningCompletedEventDto event) {
        String immigrationType = safe(event.getImmigrationType());

        switch (immigrationType) {
            case INBOUND:
                return evaluateInbound(event);
            case OUTBOUND:
                return evaluateOutbound(event, false);
            case TRANSIT:
                // 過境: run outbound logic with transit=true
                return evaluateOutbound(event, true);
            default:
                log.warn("Unrecognised immigrationType='{}', defaulting to clear+exception", immigrationType);
                return ErcDecision.inbound(false, null, null, null, false, true,
                        "unknown immigrationType=" + immigrationType);
        }
    }

    /**
     * 入境 (inbound, immigrationType=1) decision.
     * Delegates to {@link InServiceDecisionDomainService} — migrated from APPRule InServiceDecisionEngine.
     */
    private ErcDecision evaluateInbound(ScreeningCompletedEventDto event) {
        EntryCheckCompatDto entry = event.getEntryOrExitResponse();
        AccurateMatchCompatDto accurate = event.getAccurateMatchResponse();

        String entryRcode    = entry != null ? entry.getRcode()       : "";
        String entryResult   = entry != null ? entry.getResult()      : "";
        String applicantType = entry != null ? entry.getApplicantType() : "";
        String accurateRcode = accurate != null ? accurate.getRcode() : "";

        List<InRestraint> restrains = toInRestraints(accurate);

        log.debug("evaluateInbound entryRcode={} applicantType={} accurateRcode={} restrainCount={}",
                entryRcode, applicantType, accurateRcode, restrains.size());

        return inServiceDomainService.evaluate(
                entryRcode, entryResult, applicantType,
                accurateRcode, restrains, enable2z);
    }

    /**
     * 出境 / 過境 (outbound, immigrationType=5/3) decision.
     * Delegates to {@link OutServiceDecisionDomainService} — migrated from APPRule OutServiceDecisionEngine.
     *
     * @param transit {@code true} when immigrationType is "3" (過境)
     */
    private ErcDecision evaluateOutbound(ScreeningCompletedEventDto event, boolean transit) {
        EntryCheckCompatDto exitResp = event.getEntryOrExitResponse();
        AccurateMatchCompatDto accOut = event.getAccMatchOutResponse();
        AccurateMatchCompatDto fzOut  = event.getFzMatchOutResponse();

        String alRcode   = accOut != null ? accOut.getRcode() : "0000";
        String accResult = accOut != null ? accOut.getResult() : "";

        List<Restraint> accRestrains = toRestraints(accOut);
        List<Restraint> fzRestrains  = toRestraints(fzOut);

        // rrr (in/out direction flag) derived from immigrationType
        String rrr     = TRANSIT.equals(safe(event.getImmigrationType())) ? "3" : "5";
        boolean out    = OUTBOUND.equals(safe(event.getImmigrationType()));
        // gotoChina: not available in this event; default false
        boolean gotoChina = false;
        // nation: not directly in event; extract from exit resp if available (not present here)
        String nation = "";

        log.debug("evaluateOutbound alRcode={} transit={} out={} accRestrainsCount={} fzRestrainsCount={}",
                alRcode, transit, out, accRestrains.size(), fzRestrains.size());

        return outServiceDomainService.evaluate(
                alRcode, rrr, transit, out, gotoChina, nation,
                accResult, accRestrains, fzRestrains);
    }

    // -------------------------------------------------------------------------
    // Step 2: Build ReplyMessage — uses existing ReplyMessageComposer
    // -------------------------------------------------------------------------

    private String buildReplyMessage(ScreeningCompletedEventDto event, ErcDecision decision) {
        // Build a minimal screening snapshot usable by ReplyMessageComposer
        com.mitac.rule_engine.domain.model.ScreeningEventSnapshot snapshot =
                com.mitac.rule_engine.domain.model.ScreeningEventSnapshot.of(
                        event.getEventId(),
                        event.getFlightNo(),
                        event.getFlightDate(),
                        event.getMainDocNo(),
                        event.getImmigrationType(),
                        event.getStatus(),
                        event.getTxn(),
                        decision.erc(),
                        decision.msgCode(),
                        null,
                        decision.handled(),
                        decision.exception(),
                        event.getCompletedAt());

        com.mitac.rule_engine.domain.model.ReplyEnvelope envelope =
                com.mitac.rule_engine.domain.model.ReplyEnvelope.of(
                        "TWNNIA", "AIRWAY", "ZZ",
                        safe(event.getTxn()),
                        "TWNIA", "TWNNIA", "ZZ", "AIRWAY",
                        // paxlstGroupRef → UNE 第 2 欄（UNG group ref），對齊 OnewayServEDI UNEreply()
                        // fallback 使用 txn（等同 eappapi 以同一 reference 兼代 UNG 與 UNB 的做法）
                        nonBlank(event.getPaxlstGroupRef(), safe(event.getTxn())),
                        "1", "9",
                        // paxlstInterchangeRef → UNZ 第 2 欄（UNB interchange ref），對齊 UNZreply()
                        nonBlank(event.getPaxlstInterchangeRef(), safe(event.getTxn())),
                        event.getCompletedAt());

        com.mitac.rule_engine.domain.model.FlightLeg flight =
                com.mitac.rule_engine.domain.model.FlightLeg.of(
                        safe(event.getTxn()),
                        safe(event.getFlightNo()),
                        toDtm201Value(event.getDepartTime()),
                        toDtm201Value(event.getArriveTime()),
                        safe(event.getDepartAirport()),
                        safe(event.getArriveAirport()));

        com.mitac.rule_engine.domain.model.PassengerIdentifiers passenger =
                com.mitac.rule_engine.domain.model.PassengerIdentifiers.of(
                        safe(event.getTxn()),
                        safe(event.getAbo()));

        // sanitizeForDatabase=true mirrors OnewayServEDI replace("'", ",") before DB write
        ReplyMessageBuildOptions opts = new ReplyMessageBuildOptions(
                null, false, "UNA:+.? '", false, true,
                com.mitac.rule_engine.domain.model.EdiCharacterMapping.identity());

        com.mitac.rule_engine.domain.model.OnewayReplyMessageRequest req =
                com.mitac.rule_engine.domain.model.OnewayReplyMessageRequest.of(
                        snapshot, envelope, flight, passenger, opts);

        return replyMessageComposer.compose(req);
    }

    // -------------------------------------------------------------------------
    // Step 3: Persist AppCUSRES — mirrors OnewayServEDI insertAppCusres()
    // -------------------------------------------------------------------------

    private void persistAppCusres(AppCusresPreview preview) {
        log.info("persistAppCusres CusresId={} PaxlstId={}", preview.cusresId(), preview.paxlstId());
        appCusresPort.insert(preview.cusresId(), preview.paxlstId(), preview.replyMessage());
    }

    private AppCusresPreview buildAppCusresPreview(ScreeningCompletedEventDto event, String replyMessage) {
        // CusresId: UUID without dashes (same as OnewayServEDI getUuid())
        String cusresId = UUID.randomUUID().toString().replace("-", "");
        // PaxlstId: use txn as PaxlstId (mirrors paxlstid role in Oneway flow)
        String paxlstId = safe(event.getTxn());
        return AppCusresPreview.of(cusresId, paxlstId, replyMessage);
    }

    // -------------------------------------------------------------------------
    // DTO → domain model conversions (APPRule migration mapping)
    // -------------------------------------------------------------------------

    /** Convert AccurateMatchCompatDto restrains to domain InRestraint list (入境). */
    private static List<InRestraint> toInRestraints(AccurateMatchCompatDto resp) {
        if (resp == null || resp.getRestrains() == null) return Collections.emptyList();
        return resp.getRestrains().stream()
                .filter(r -> r != null)
                .map(r -> InRestraint.of(safe(r.getTableId()), safe(r.getFileType()), safe(r.getCtrlMark())))
                .collect(Collectors.toList());
    }

    /** Convert AccurateMatchCompatDto restrains to domain Restraint list (出境). */
    private static List<Restraint> toRestraints(AccurateMatchCompatDto resp) {
        if (resp == null || resp.getRestrains() == null) return Collections.emptyList();
        return resp.getRestrains().stream()
                .filter(r -> r != null)
                .map(r -> Restraint.of(
                        safe(r.getTableId()),
                        safe(r.getDeal()),
                        safe(r.getFileType()),
                        safe(r.getDealChinese())))
                .collect(Collectors.toList());
    }

    private static String safe(String v) {
        return v == null ? "" : v;
    }

    /** 若 value 為 null 或空白則回傳 fallback，對齊 ReplyMessageComposer.nonBlank() 語意。 */
    private static String nonBlank(String value, String fallback) {
        return (value == null || value.trim().isEmpty()) ? fallback : value;
    }

    /**
     * DTM+189/232 values should be yyMMddHHmm; screening may provide yyyyMMddHHmm.
     */
    private static String toDtm201Value(String raw) {
        String value = safe(raw).trim();
        if (value.length() == 12 && value.chars().allMatch(Character::isDigit)) {
            return value.substring(2);
        }
        return value;
    }
}
