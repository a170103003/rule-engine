package com.mitac.rule_engine.domain.service;

import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.InRestraint;

import java.util.List;

/**
 * Domain service: inbound-service (入境) ERC decision rules.
 * Pure logic — no Spring, no I/O, fully unit-testable without a container.
 *
 * <p>Rule precedence:
 * <ol>
 *   <li>entryRcode must be 0000 or 0301, otherwise no decision.</li>
 *   <li>applicantType "T" → always clear.</li>
 *   <li>accurateMatch rcode 0000 + empty restrains → clear.</li>
 *   <li>accurateMatch rcode 0000 + restrains → apply restrain rules.</li>
 *   <li>accurateMatch rcode starts with "04" → clear with exception.</li>
 *   <li>All other cases → clear with exception.</li>
 * </ol>
 */
public class InServiceDecisionDomainService {

    private static final String ERC_CLEARED           = "ERC+0Z'FTX+00+++STATUS IS CLEARED'";
    private static final String ERC_INBOUND_PROHIBITED = "ERC+1Z'FTX+99+++INBOUND PROHIBITED'";
    private static final String ERC_2Z                = "ERC+2Z'FTX+22+++DO NOT BOARD WITHOUT A VISA OR ENTRY PERMIT'";

    /**
     * Evaluate inbound decision.
     *
     * @param entryRcode       rcode from entry-check service
     * @param entryResult      result text from entry-check service
     * @param applicantType    applicant type ("T" = transit)
     * @param accurateRcode    rcode from accurate-match lookup
     * @param accurateRestrains restraint list from accurate-match lookup
     * @param enable2z         whether the 2Z (visa warning) code is enabled
     * @return ErcDecision value object
     */
    public ErcDecision evaluate(String entryRcode,
                                String entryResult,
                                String applicantType,
                                String accurateRcode,
                                List<InRestraint> accurateRestrains,
                                boolean enable2z) {

        String safeEntryRcode = safe(entryRcode);
        if (!"0000".equals(safeEntryRcode) && !"0301".equals(safeEntryRcode)) {
            return ErcDecision.inbound(
                    false, null, null, null, false, false,
                    "entryCheck rcode is not 0000/0301, no inbound decision applied");
        }

        if ("T".equals(safe(applicantType))) {
            String log = "entryCheck applicantType T, clear. entryCheckResp.getRcode:"
                    + safeEntryRcode + " entryCheckResp.getResult():" + safe(entryResult);
            return ErcDecision.inbound(true, ERC_CLEARED, "00", "00", false, false, log);
        }

        String alRcode = safe(accurateRcode);
        if ("0000".equals(alRcode)) {
            List<InRestraint> restraints = safeList(accurateRestrains);
            if (restraints.isEmpty()) {
                return ErcDecision.inbound(true, ERC_CLEARED, "00", "00", false, false,
                        "accurateMatch rcode=0000 and restrains empty, clear");
            }
            RuleResult result = applyRestrainRules(restraints, enable2z);
            return ErcDecision.inbound(true, result.erc(), result.msgCode(), result.msgCode(),
                    false, false, result.processLog());
        }

        if (alRcode.length() >= 2 && alRcode.startsWith("04")) {
            return ErcDecision.inbound(true, ERC_CLEARED, "00", "00", false, true,
                    "accurateMatch rcode starts with 04, clear with exception=true");
        }

        return ErcDecision.inbound(true, ERC_CLEARED, null, null, false, true,
                "accurateMatchResp is null or unsupported rcode, clear with exception=true");
    }

    // -------------------------------------------------------------------------
    // Internal rule application
    // -------------------------------------------------------------------------

    private RuleResult applyRestrainRules(List<InRestraint> restraints, boolean enable2z) {
        boolean reply2Z    = false;
        boolean reply1Z    = false;
        boolean replyClear = false;

        for (InRestraint r : restraints) {
            String tableId  = safe(r.tableId());
            String fileType = safe(r.fileType());
            String ctrlMark = safe(r.ctrlMark());

            switch (tableId) {
                case "6" -> {
                    if ("E".equals(fileType)) {
                        if ("N".equals(ctrlMark)) reply2Z = true;
                        else                       reply1Z = true;
                    } else if ("6".equals(fileType)) {
                        if ("E".equals(ctrlMark)) reply2Z = true;
                        else                       reply1Z = true;
                    } else {
                        reply1Z = true;
                    }
                }
                case "47", "56" -> reply2Z = true;
                case "53"       -> replyClear = true;
                case "4"        -> { return new RuleResult(ERC_CLEARED, "00", "tableId=4 override to clear"); }
                default         -> reply1Z = true;
            }
        }

        if (!reply1Z && reply2Z) {
            if (!enable2z) {
                return new RuleResult(ERC_CLEARED + "2Z", "22", "reply2Z but app.function.2z disabled");
            }
            return new RuleResult(ERC_2Z, "22", "reply2Z enabled");
        }
        if (replyClear) {
            return new RuleResult(ERC_CLEARED, "00", "replyClear=true");
        }
        return new RuleResult(ERC_INBOUND_PROHIBITED, "99", "default reply1Z");
    }

    // -------------------------------------------------------------------------
    // Null-safe helpers
    // -------------------------------------------------------------------------

    private static String safe(String v) { return v == null ? "" : v; }

    private static List<InRestraint> safeList(List<InRestraint> v) {
        return v == null ? List.of() : v;
    }

    private record RuleResult(String erc, String msgCode, String processLog) {}
}
