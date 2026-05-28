package com.mitac.rule_engine.domain.service;
import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.Restraint;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
/**
 * Domain service: outbound-service (出境) ERC decision rules.
 * Pure logic — no Spring, no I/O, fully unit-testable without a container.
 */
public class OutServiceDecisionDomainService {
    private static final String ERC_CLEARED = "ERC+0Z'FTX+00+++STATUS IS CLEARED'";
    private static final String MSG_CLEARED = "00";
    public ErcDecision evaluate(String alRcode, String rrr, boolean transit, boolean out,
                                boolean gotoChina, String nation, String accResult,
                                List<Restraint> accRestrains, List<Restraint> fzRestrains) {
        if (!"0000".equals(alRcode)) {
            String safeRcode = safe(alRcode);
            String reason = safeRcode.startsWith("04")
                    ? "SingleApe parity: ALRcode startsWith 04 -> clear with exception"
                    : "SingleApe parity: ALRcode not 0000 -> clear with exception";
            return ErcDecision.outbound(true, ERC_CLEARED, MSG_CLEARED, MSG_CLEARED,
                    false, true, "00", reason + ", alRcode=" + safeRcode);
        }
        List<Restraint> safeAcc = safeList(accRestrains);
        List<Restraint> safeFz  = safeList(fzRestrains);
        if (safeAcc.isEmpty() && safeFz.isEmpty()) {
            String log = "accMatchOutResp.getRcode:" + safe(alRcode)
                    + " accMatchOutResp.getResult():" + safe(accResult);
            return ErcDecision.outbound(true, ERC_CLEARED, MSG_CLEARED, MSG_CLEARED,
                    false, false, "00", log);
        }
        ConversionResult conversion = convertRcode2ErcOutService(alRcode, rrr, transit, out, gotoChina, nation, safeFz, safeAcc);
        String msgCode = conversion.erc().contains("ERC+1Z") ? "99" : "00";
        return ErcDecision.outbound(true, conversion.erc(), msgCode, msgCode,
                false, false, conversion.tableIdAndTypeCode(),
                "outService convert APE result to ERC string:" + conversion.erc());
    }
    private ConversionResult convertRcode2ErcOutService(String alRcode, String rrr,
                                                        boolean transit, boolean out,
                                                        boolean gotoChina, String nation,
                                                        List<Restraint> fzRestrains,
                                                        List<Restraint> accRestrains) {
        String normalizedRrr = normalizeRrr(rrr);
        List<Restraint> merged = new ArrayList<>(fzRestrains.size() + accRestrains.size());
        merged.addAll(fzRestrains);
        merged.addAll(accRestrains);
        List<String>  tableIds          = new ArrayList<>();
        StringBuilder fullStr           = new StringBuilder();
        StringBuilder tableIdAndTypeCode = new StringBuilder();
        Map<String, String> susMap = buildSusMap();
        for (Restraint item : merged) {
            if (item == null || isBlank(item.tableId())) continue;
            String tableId    = safe(item.tableId());
            String dealOrType = !isBlank(item.deal()) ? item.deal() : safe(item.fileType());
            String token      = tableId + ":" + dealOrType + normalizedRrr;
            if (token.contains("13:F")) token = token.replace("13:F", "6:F");
            tableIds.add(token);
            fullStr.append(token).append(",");
            if ("6".equals(tableId) || "13".equals(tableId)) {
                String dealChinese = safe(item.dealChinese());
                for (Map.Entry<String, String> entry : susMap.entrySet()) {
                    if (!entry.getKey().equals(dealOrType) && dealChinese.contains(entry.getValue())) {
                        if ("M".equals(entry.getKey()) && dealChinese.contains("\uff08" + entry.getValue() + "\uff09")) {
                            continue;
                        }
                        String extra = tableId + ":" + entry.getKey() + normalizedRrr;
                        tableIds.add(extra);
                        fullStr.append(extra).append(",");
                        tableIdAndTypeCode.append(tableId).append(":").append(entry.getKey()).append(",");
                    } else if (entry.getKey().equals(dealOrType)) {
                        tableIdAndTypeCode.append(tableId).append(":F,");
                    }
                }
            } else {
                tableIdAndTypeCode.append(tableId).append(",");
            }
        }
        String tableIdCode = tableIdAndTypeCode.length() > 0
                ? tableIdAndTypeCode.substring(0, tableIdAndTypeCode.length() - 1)
                : "00";
        String    inspectText = trimHeadTail(fullStr.toString());
        ApeResult ape         = ape2Ftx(inspectText, transit, out, gotoChina, nation);
        String    erc         = ape.erc();
        if (transit && erc.contains("ERC+1Z") && !out) {
            erc = ERC_CLEARED;
        }
        return new ConversionResult(erc, tableIdCode);
    }
    private ApeResult ape2Ftx(String messageText, boolean transit, boolean out,
                               boolean gotoChina, String nation) {
        String erc     = ERC_CLEARED;
        String msgCode = "00";
        if (isBlank(messageText)) return new ApeResult(erc, msgCode);
        String[] splitMesg = messageText.trim().split(",");
        for (String token : splitMesg) {
            String[] ctx   = token.split(":");
            if (ctx.length == 0) continue;
            String table = safe(ctx[0]);
            String deal  = ctx.length > 1 ? safe(ctx[1]).replace(";", "") : "";
            String inOut = ctx.length > 2 ? safe(ctx[2]) : "";
            switch (table) {
                case "6", "13" -> {
                    if ("F".equals(deal)) {
                        erc     = prohibitedByDirection(inOut);
                        msgCode = "99";
                        return new ApeResult(erc, msgCode);
                    }
                    msgCode = switch (deal) {
                        case "E"           -> "02";
                        case "M", "R", "D" -> "03";
                        case "B"           -> "04";
                        case "A"           -> "05";
                        case "C"           -> "06";
                        default            -> "00";
                    };
                    if (splitMesg.length > 1) return new ApeResult(erc, msgCode);
                }
                case "1", "2", "16" -> {
                    erc     = prohibitedByDirection(inOut);
                    msgCode = "99";
                    return new ApeResult(erc, msgCode);
                }
                case "4" -> {
                    msgCode = "01";
                    if (splitMesg.length > 1) return new ApeResult(erc, msgCode);
                }
                case "15" -> {
                    msgCode = "11";
                    if (splitMesg.length > 1) return new ApeResult(erc, msgCode);
                }
                case "17", "18", "19" -> {
                    if ("TWN".equalsIgnoreCase(safe(nation))) {
                        if ("5".equals(inOut) || out) {
                            erc     = "ERC+1Z'FTX+99+++OUTBOUND PROHIBITED'";
                            msgCode = "99";
                            return new ApeResult(erc, msgCode);
                        }
                        msgCode = "09";
                        if (splitMesg.length > 1) return new ApeResult(erc, msgCode);
                    } else {
                        msgCode = "09";
                        if (splitMesg.length > 1) return new ApeResult(erc, msgCode);
                    }
                }
                case "22", "23", "24", "27" -> {
                    if (out && gotoChina) {
                        erc     = "ERC+1Z'FTX+99+++OUTBOUND PROHIBITED'";
                        msgCode = "99";
                        return new ApeResult(erc, msgCode);
                    }
                    msgCode = "09";
                }
                default -> {
                    msgCode = "00";
                    if (splitMesg.length > 1) return new ApeResult(erc, msgCode);
                }
            }
        }
        return new ApeResult(erc, msgCode);
    }
    private static String prohibitedByDirection(String inOut) {
        return switch (inOut) {
            case "1" -> "ERC+1Z'FTX+99+++INBOUND PROHIBITED'";
            case "5" -> "ERC+1Z'FTX+99+++OUTBOUND PROHIBITED'";
            default  -> "ERC+1Z'FTX+99+++RESTRAIN. NO IN/OUT'";
        };
    }
    private static Map<String, String> buildSusMap() {
        Map<String, String> m = new HashMap<>();
        m.put("A", "\u56b4\u67e5");
        m.put("B", "\u6ce8\u6aa2");
        m.put("C", "\u6263\u4eba\uff08\u7559\u7f6e\uff09");
        m.put("D", "\u544a\u77e5\uff08\u96fb\u544a\uff09");
        m.put("E", "\u8ddf\u76e3");
        m.put("F", "\u7981\u5165\uff08\u7981\u51fa\uff09");
        m.put("G", "\u9632\u5077\u6e21");
        m.put("H", "\u6263\u8b49");
        m.put("I", "\u8a3b\u92b7\u52a0\u7c3d");
        m.put("J", "\u51fd\u544a\u8b66\u65b9");
        m.put("K", "\u7d04\u8ac7");
        m.put("L", "\u5176\u4ed6");
        m.put("M", "\u96fb\u544a");
        m.put("N", "\u4e0d\u5f97\u4ee5\u514d\u7c3d\u8b49\u65b9\u5f0f\u5165\u5883");
        m.put("P", "\u63011\uff14\u5929\u6709\u6548\u7c3d\u8b49\u4e14\u7121\u5176\u4ed6\u7ba1\u5236\u4e8b\u7531\u8005\uff0c\u51c6\u4e88\u5165\u5883");
        m.put("X", "\u64a4\u7ba1");
        m.put("R", "\u7c21\u8a0a");
        return m;
    }
    private static String trimHeadTail(String src) {
        String n = safe(src);
        n = n.replaceAll("^[^a-zA-Z0-9]+", "");
        n = n.replaceAll("[^a-zA-Z0-9]+$", "");
        return n;
    }
    private static String normalizeRrr(String value) {
        String n = safe(value).trim();
        if (n.isEmpty()) return "";
        return n.startsWith(":") ? n : ":" + n;
    }
    private static String safe(String v)              { return v == null ? "" : v; }
    private static boolean isBlank(String v)          { return safe(v).isBlank(); }
    private static List<Restraint> safeList(List<Restraint> v) { return v == null ? List.of() : v; }
    private record ApeResult(String erc, String msgCode) {}
    private record ConversionResult(String erc, String tableIdAndTypeCode) {}
}