package com.mitac.rule_engine.interfaces;

import com.mitac.rule_engine.application.InServiceDecisionUseCase;
import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.InRestraint;
import com.mitac.rule_engine.interfaces.dto.InRestrainDto;
import com.mitac.rule_engine.interfaces.dto.InServiceDecisionRequest;
import com.mitac.rule_engine.interfaces.dto.InServiceDecisionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * HTTP adapter — inbound-service (入境) ERC decision endpoint.
 * Intentionally thin: maps JSON ↔ domain objects, delegates to use case.
 */
@RestController
@RequestMapping("/api/v1/apprules")
public class InServiceDecisionController {

    private static final Logger log = LoggerFactory.getLogger(InServiceDecisionController.class);

    private final InServiceDecisionUseCase useCase;

    public InServiceDecisionController(InServiceDecisionUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/in-service/decision")
    public ResponseEntity<InServiceDecisionResponse> evaluate(@RequestBody InServiceDecisionRequest req) {
        int restrainCount = req.accurateRestrains() == null ? 0 : req.accurateRestrains().size();
        log.info("in-service decision request entryRcode={} applicantType={} accurateRcode={} restrainCount={} enable2z={}",
                req.entryRcode(), req.applicantType(), req.accurateRcode(), restrainCount, req.enable2z());
        List<InRestraint> restraints = toDomain(req.accurateRestrains());
        ErcDecision decision = useCase.execute(
                req.entryRcode(), req.entryResult(), req.applicantType(),
                req.accurateRcode(), restraints,
                Boolean.TRUE.equals(req.enable2z()));
        log.info("in-service decision response handled={} erc={} msgCode={} exception={}",
                decision.handled(), decision.erc(), decision.msgCode(), decision.exception());
        return ResponseEntity.ok(toResponse(decision));
    }

    // -------------------------------------------------------------------------
    // Mapping helpers
    // -------------------------------------------------------------------------

    private static List<InRestraint> toDomain(List<InRestrainDto> dtos) {
        if (dtos == null) return List.of();
        return dtos.stream()
                .map(d -> InRestraint.of(d.tableId(), d.fileType(), d.ctrlMark()))
                .toList();
    }

    private static InServiceDecisionResponse toResponse(ErcDecision d) {
        return new InServiceDecisionResponse(
                d.handled(), d.erc(), d.msgCode(), d.theMsgCode(),
                d.timeout(), d.exception(), d.processLog());
    }
}
