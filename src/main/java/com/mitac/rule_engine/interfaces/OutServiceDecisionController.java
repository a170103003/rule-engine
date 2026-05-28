package com.mitac.rule_engine.interfaces;

import com.mitac.rule_engine.application.OutServiceDecisionUseCase;
import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.Restraint;
import com.mitac.rule_engine.interfaces.dto.OutServiceDecisionRequest;
import com.mitac.rule_engine.interfaces.dto.OutServiceDecisionResponse;
import com.mitac.rule_engine.interfaces.dto.RestrainDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * HTTP adapter — outbound-service (出境) ERC decision endpoint.
 * Intentionally thin: maps JSON ↔ domain objects, delegates to use case.
 */
@RestController
@RequestMapping("/api/v1/apprules")
public class OutServiceDecisionController {

    private static final Logger log = LoggerFactory.getLogger(OutServiceDecisionController.class);

    private final OutServiceDecisionUseCase useCase;

    public OutServiceDecisionController(OutServiceDecisionUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/out-service/decision")
    public ResponseEntity<OutServiceDecisionResponse> evaluate(@RequestBody OutServiceDecisionRequest req) {
        int accRestrainCount = req.accRestrains() == null ? 0 : req.accRestrains().size();
        int fzRestrainCount = req.fzRestrains() == null ? 0 : req.fzRestrains().size();
        log.info("out-service decision request alRcode={} transit={} out={} gotoChina={} accRestrainCount={} fzRestrainCount={}",
                req.alRcode(), req.transit(), req.out(), req.gotoChina(), accRestrainCount, fzRestrainCount);
        List<Restraint> accRestrains = toDomain(req.accRestrains());
        List<Restraint> fzRestrains  = toDomain(req.fzRestrains());
        ErcDecision decision = useCase.execute(
                req.alRcode(), req.rrr(), req.transit(), req.out(), req.gotoChina(),
                req.nation(), req.accResult(), accRestrains, fzRestrains);
        log.info("out-service decision response handled={} erc={} msgCode={} exception={} tableIdAndTypeCode={}",
                decision.handled(), decision.erc(), decision.msgCode(), decision.exception(), decision.tableIdAndTypeCode());
        return ResponseEntity.ok(toResponse(decision));
    }

    // -------------------------------------------------------------------------
    // Mapping helpers
    // -------------------------------------------------------------------------

    private static List<Restraint> toDomain(List<RestrainDto> dtos) {
        if (dtos == null) return List.of();
        return dtos.stream()
                .map(d -> Restraint.of(d.tableId(), d.deal(), d.fileType(), d.dealChinese()))
                .toList();
    }

    private static OutServiceDecisionResponse toResponse(ErcDecision d) {
        return new OutServiceDecisionResponse(
                d.handled(), d.erc(), d.msgCode(), d.theMsgCode(),
                d.timeout(), d.exception(), d.tableIdAndTypeCode(), d.processLog());
    }
}
