package com.mitac.rule_engine.domain.service;

import com.mitac.rule_engine.domain.model.EdiCharacterMapping;
import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.FlightLeg;
import com.mitac.rule_engine.domain.model.OnewayReplyMessageRequest;
import com.mitac.rule_engine.domain.model.PassengerIdentifiers;
import com.mitac.rule_engine.domain.model.ReplyEnvelope;
import com.mitac.rule_engine.domain.model.ReplyMessageBuildOptions;
import com.mitac.rule_engine.domain.model.ReplyMessageMetadata;
import com.mitac.rule_engine.domain.model.ScreeningEventSnapshot;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Builds the final ReplyMessage used for AppCUSRES insertion.
 *
 * <p>Composition mirrors OnewayServEDI:
 * <ul>
 *   <li>optional TID prefix (`getNotDefaultTID()`)</li>
 *   <li>UNA header (`getUNA()`)</li>
 *   <li>CUSRES body (`CusRes.getCUSRES()` equivalent)</li>
 *   <li>optional new-character translation (`ServiceChars.replyWithNewChars(...)`)</li>
 *   <li>optional DB sanitizing (`replace("'", ",")`)</li>
 * </ul>
 */
@Service
public class ReplyMessageComposer {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyMMdd:HHmm");
    private static final Pattern ERC_PATTERN = Pattern.compile("ERC\\+([^']+)'FTX\\+([^+]+)\\+\\+\\+([^']*)'");

    public String compose(ReplyMessageMetadata metadata,
                          ErcDecision decision,
                          ReplyMessageBuildOptions options) {
        String body = composeCusresBody(metadata, decision);
        if (options.useNewChars()) {
            body = applyNewChars(body, options.charMapping());
        }

        StringBuilder reply = new StringBuilder();
        if (options.includeTid() && !isBlank(options.tid())) {
            reply.append("TID=").append(options.tid());
        }
        reply.append(nonBlank(options.una(), "UNA:+.? '")).append(body);

        String result = reply.toString();
        if (options.sanitizeForDatabase()) {
            result = result.replace("'", ",");
        }
        return result;
    }

    /**
     * Oneway-aligned ReplyMessage builder.
     *
     * <p>Output structure:
     * TID + UNA + UNB + UNG + UNH + BGM + RFF(TN) + RFF(AF) + DTM(189) + DTM(232)
     * + LOC(125) + LOC(87) + ERP + RFF(AVF) + RFF(ABO) + ERC + FTX + UNT + UNE + UNZ
     */
    public String compose(OnewayReplyMessageRequest request) {
        OnewayReplyMessageRequest safeRequest = ensureRequest(request);
        ReplyMessageBuildOptions options = safeOptions(safeRequest.buildOptions());

        List<String> headerSegments = new ArrayList<>();
        addIfPresent(headerSegments, buildUnb(safeRequest.envelope()));
        addIfPresent(headerSegments, buildUng(safeRequest.envelope()));
        addIfPresent(headerSegments, buildUnh(safeRequest.envelope()));

        List<String> bodySegments = new ArrayList<>();
        bodySegments.add("BGM+962'");

        List<String> countableSegments = new ArrayList<>();

        FlightLeg flight = safeRequest.flight();
        addIfPresent(countableSegments, buildRff("TN", blankToNull(flight == null ? null : flight.transactionReference())));
        addIfPresent(countableSegments, buildRff("AF", blankToNull(flight == null ? null : flight.flightReference())));
        addIfPresent(countableSegments, buildDtm("189", blankToNull(flight == null ? null : flight.departureDateTime())));
        addIfPresent(countableSegments, buildDtm("232", blankToNull(flight == null ? null : flight.arrivalDateTime())));
        addIfPresent(countableSegments, buildLoc("125", blankToNull(flight == null ? null : flight.departureAirport())));
        addIfPresent(countableSegments, buildLoc("87", blankToNull(flight == null ? null : flight.arrivalAirport())));
        countableSegments.add("ERP+2'");

        PassengerIdentifiers passenger = safeRequest.passenger();
        addIfPresent(countableSegments, buildRff("AVF", blankToNull(passenger == null ? null : passenger.avf())));
        addIfPresent(countableSegments, buildRff("ABO", blankToNull(passenger == null ? null : passenger.abo())));

        ScreeningEventSnapshot screening = safeRequest.screening();
        ErcParts ercParts = parseScreeningErc(screening);
        countableSegments.add("ERC+" + ercParts.code() + "'");
        countableSegments.add("FTX+" + ercParts.msgCode() + "+++" + ercParts.text() + "'");

        int untCount = countableSegments.size() + 3; // group3+group4 + UNH + BGM + UNT, matching Oneway UNTreply()
        String groupReference = envelopeGroupReference(safeRequest.envelope());
        bodySegments.addAll(countableSegments);
        bodySegments.add("UNT+" + untCount + "+" + nonBlank(envelopeUnhReference(safeRequest.envelope()), "1") + "'");
        bodySegments.add("UNE+1+" + groupReference + "'");
        bodySegments.add("UNZ+1+" + nonBlank(envelopeUnzReference(safeRequest.envelope()), groupReference) + "'");

        String body = String.join("", bodySegments);
        if (options.useNewChars()) {
            body = applyNewChars(body, options.charMapping());
        }

        StringBuilder reply = new StringBuilder();
        if (options.includeTid() && !isBlank(options.tid())) {
            reply.append("TID=").append(options.tid());
        }
        reply.append(nonBlank(options.una(), "UNA:+.? '")).append(String.join("", headerSegments)).append(body);

        String result = reply.toString();
        if (options.sanitizeForDatabase()) {
            result = result.replace("'", ",");
        }
        return result;
    }

    /**
     * Builds the CUSRES body only, without TID/UNA prefix.
     */
    public String composeCusresBody(ReplyMessageMetadata metadata, ErcDecision decision) {
        ReplyMessageMetadata safeMeta = ensureMetadata(metadata);
        ErcDecision safeDecision = decision == null
                ? ErcDecision.inbound(false, null, null, null, false, true, "Reply decision missing")
                : decision;

        String erc = nonBlank(safeDecision.erc(), "ERC+0Z'FTX+00+++STATUS IS CLEARED'");
        ErcParts ercParts = parseErc(erc, safeDecision);

        List<String> messageSegments = new ArrayList<>();
        messageSegments.add("UNB+UNOA:4+" + safeMeta.senderId() + "+" + safeMeta.receiverId() + "+"
                + formatDateTime(safeMeta.messageDateTime()) + "+" + safeMeta.messageReference() + "++APP'");
        messageSegments.add("UNG+CUSRES+" + safeMeta.senderId() + "+" + safeMeta.receiverId() + "+"
                + formatDateTime(safeMeta.messageDateTime()) + "+1+UN+D:05B'");
        messageSegments.add("UNH+" + safeMeta.messageReference() + "+" + safeMeta.messageSpec() + "'");
        messageSegments.add("BGM+962'");

        if (!isBlank(safeMeta.transactionReference())) {
            messageSegments.add("RFF+TN:" + safeMeta.transactionReference() + ":::1'");
        }

        messageSegments.add("ERP+" + (safeDecision.handled() && !safeDecision.exception() ? "2" : "1") + "'");
        messageSegments.add("ERC+" + ercParts.code() + "'");
        messageSegments.add("FTX+" + ercParts.msgCode() + "+++" + ercParts.text() + "'");

        int untCount = messageSegments.size() + 1; // UNT itself is included in the count
        messageSegments.add("UNT+" + untCount + "+" + safeMeta.messageReference() + "'");
        messageSegments.add("UNE+1+" + safeMeta.messageReference() + "'");
        messageSegments.add("UNZ+1+" + safeMeta.messageReference() + "'");

        StringBuilder body = new StringBuilder();
        for (String segment : messageSegments) {
            body.append(segment);
        }
        return body.toString();
    }

    private static ReplyMessageMetadata ensureMetadata(ReplyMessageMetadata metadata) {
        if (metadata != null) {
            return metadata;
        }
        return ReplyMessageMetadata.of("TWNNIA", "AIRWAY", "00000000000000000000000000000001", "", java.time.LocalDateTime.now());
    }

    private static OnewayReplyMessageRequest ensureRequest(OnewayReplyMessageRequest request) {
        if (request != null) {
            return request;
        }
        return OnewayReplyMessageRequest.of(
                ScreeningEventSnapshot.of(null, null, null, null, null, null, null, null, null, null, false, false, null),
                ReplyEnvelope.of("TWNNIA", "AIRWAY", "ZZ", "000000001", "TWNIA",
                        "TWNNIA", "ZZ", "AIRWAY", "0001", "1", "9", "000000000001", java.time.LocalDateTime.now()),
                FlightLeg.of(null, null, null, null, null, null),
                PassengerIdentifiers.of(null, null),
                ReplyMessageBuildOptions.defaultOptions());
    }

    private static ReplyMessageBuildOptions safeOptions(ReplyMessageBuildOptions options) {
        return options == null ? ReplyMessageBuildOptions.defaultOptions() : options;
    }

    private static String buildUnb(ReplyEnvelope envelope) {
        if (envelope == null) {
            return "";
        }
        String sender = blankToNull(envelope.unbSender());
        String receiver = blankToNull(envelope.unbReceiver());
        String qualifier = blankToNull(envelope.unbReceiverQualifier());
        String controlRef = blankToNull(envelope.unbControlReference());
        String application = blankToNull(envelope.unbApplication());
        if (isBlank(sender) && isBlank(receiver) && isBlank(controlRef) && isBlank(application)) {
            return "";
        }
        StringBuilder s = new StringBuilder("UNB+UNOA:4");
        s.append("+").append(nonBlank(sender, ""));
        s.append("+").append(nonBlank(receiver, ""));
        if (!isBlank(qualifier)) {
            s.append(":").append(qualifier);
        }
        s.append("+").append(formatEnvelopeDateTime(envelope.messageDateTime()));
        s.append("+").append(nonBlank(controlRef, ""));
        s.append("++").append(nonBlank(application, ""));
        s.append("'");
        return s.toString();
    }

    private static String buildUng(ReplyEnvelope envelope) {
        if (envelope == null) {
            return "";
        }
        String sender = blankToNull(envelope.ungSender());
        String senderQualifier = blankToNull(envelope.ungSenderQualifier());
        String receiver = blankToNull(envelope.ungReceiver());
        String groupReference = blankToNull(envelope.groupReference());
        if (isBlank(sender) && isBlank(receiver) && isBlank(groupReference)) {
            return "";
        }
        StringBuilder s = new StringBuilder("UNG+CUSRES");
        s.append("+").append(nonBlank(sender, ""));
        if (!isBlank(senderQualifier)) {
            s.append(":").append(senderQualifier);
        }
        s.append("+").append(nonBlank(receiver, ""));
        s.append("+").append(formatEnvelopeDateTime(envelope.messageDateTime()));
        s.append("+").append(nonBlank(groupReference, ""));
        s.append("+UN+D:05B'");
        return s.toString();
    }

    private static String buildUnh(ReplyEnvelope envelope) {
        if (envelope == null) {
            return "";
        }
        String ref = blankToNull(envelope.unhReference());
        String control = blankToNull(envelope.unhControlReference());
        if (isBlank(ref) && isBlank(control)) {
            return "";
        }
        StringBuilder s = new StringBuilder("UNH+").append(nonBlank(ref, "1"));
        s.append("+CUSRES:D:05B:UN:IATA");
        if (!isBlank(control)) {
            s.append("+").append(control);
        }
        s.append("'");
        return s.toString();
    }

    private static String buildRff(String qualifier, String value) {
        if (isBlank(value)) {
            return "";
        }
        return "RFF+" + qualifier + ":" + value + "'";
    }

    private static String buildDtm(String qualifier, String value) {
        if (isBlank(value)) {
            return "";
        }
        return "DTM+" + qualifier + ":" + value + ":201'";
    }

    private static String buildLoc(String qualifier, String value) {
        if (isBlank(value)) {
            return "";
        }
        return "LOC+" + qualifier + "+" + value + "'";
    }

    private static ErcParts parseScreeningErc(ScreeningEventSnapshot screening) {
        if (screening == null) {
            return new ErcParts("0Z", "00", "STATUS IS CLEARED");
        }
        String erc = nonBlank(screening.erc(), "ERC+0Z'FTX+00+++STATUS IS CLEARED'");
        Matcher matcher = ERC_PATTERN.matcher(erc);
        if (matcher.find()) {
            return new ErcParts(matcher.group(1), matcher.group(2), matcher.group(3));
        }
        String code = safeCode(erc);
        String text = nonBlank(screening.ftxText(), switch (code) {
            case "2Z" -> "DO NOT BOARD WITHOUT A VISA OR ENTRY PERMIT";
            case "1Z" -> "INBOUND PROHIBITED";
            default -> "STATUS IS CLEARED";
        });
        return new ErcParts(code, safeMsgCode(screening.msgCode()), text);
    }

    private static String formatEnvelopeDateTime(java.time.LocalDateTime dt) {
        java.time.LocalDateTime safe = dt == null ? java.time.LocalDateTime.now() : dt;
        return DATE_TIME.format(safe);
    }

    private static String envelopeGroupReference(ReplyEnvelope envelope) {
        return envelope == null ? "" : nonBlank(envelope.groupReference(), "");
    }

    private static String envelopeUnhReference(ReplyEnvelope envelope) {
        return envelope == null ? "" : nonBlank(envelope.unhReference(), "1");
    }

    private static String envelopeUnzReference(ReplyEnvelope envelope) {
        return envelope == null ? "" : nonBlank(envelope.unzReference(), envelopeGroupReference(envelope));
    }

    private static void addIfPresent(List<String> segments, String segment) {
        if (!isBlank(segment)) {
            segments.add(segment);
        }
    }

    private static String applyNewChars(String source, EdiCharacterMapping mapping) {
        if (mapping == null) {
            return source;
        }
        return mapping.applyTo(source);
    }

    private static String formatDateTime(java.time.LocalDateTime dt) {
        java.time.LocalDateTime safe = dt == null ? java.time.LocalDateTime.now() : dt;
        return DATE_TIME.format(safe);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String nonBlank(String value, String fallback) {
        return isBlank(value) ? fallback : value;
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static ErcParts parseErc(String erc, ErcDecision decision) {
        Matcher matcher = ERC_PATTERN.matcher(erc);
        if (matcher.find()) {
            return new ErcParts(matcher.group(1), matcher.group(2), matcher.group(3));
        }

        String code = safeCode(decision);
        String text = switch (code) {
            case "0Z" -> "STATUS IS CLEARED";
            case "2Z" -> "DO NOT BOARD WITHOUT A VISA OR ENTRY PERMIT";
            case "1Z" -> "INBOUND PROHIBITED";
            default -> "STATUS IS CLEARED";
        };
        return new ErcParts(code, safeMsgCode(decision), text);
    }

    private static String safeCode(ErcDecision decision) {
        if (decision == null || isBlank(decision.erc())) {
            return "0Z";
        }
        String erc = decision.erc().toUpperCase(Locale.ROOT);
        if (erc.contains("ERC+2Z")) return "2Z";
        if (erc.contains("ERC+1Z")) return "1Z";
        return "0Z";
    }

    private static String safeMsgCode(ErcDecision decision) {
        if (decision == null || isBlank(decision.msgCode())) {
            return "00";
        }
        return decision.msgCode();
    }

    private static String safeCode(String erc) {
        String value = erc == null ? "" : erc.toUpperCase(Locale.ROOT);
        if (value.contains("ERC+2Z")) return "2Z";
        if (value.contains("ERC+1Z")) return "1Z";
        return "0Z";
    }

    private static String safeMsgCode(String msgCode) {
        return isBlank(msgCode) ? "00" : msgCode;
    }

    private record ErcParts(String code, String msgCode, String text) {
    }
}
