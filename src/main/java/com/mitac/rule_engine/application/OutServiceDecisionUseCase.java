package com.mitac.rule_engine.application;

import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.Restraint;
import com.mitac.rule_engine.domain.service.OutServiceDecisionDomainService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application use case: evaluate outbound-service (出境) ERC decision.
 * Orchestrates input mapping and delegates to the domain service.
 */
@Service
public class OutServiceDecisionUseCase {

    private final OutServiceDecisionDomainService domainService;

    public OutServiceDecisionUseCase(OutServiceDecisionDomainService domainService) {
        this.domainService = domainService;
    }

    public ErcDecision execute(String alRcode,
                               String rrr,
                               boolean transit,
                               boolean out,
                               boolean gotoChina,
                               String nation,
                               String accResult,
                               List<Restraint> accRestrains,
                               List<Restraint> fzRestrains) {
        return domainService.evaluate(
                alRcode, rrr, transit, out, gotoChina, nation,
                accResult, accRestrains, fzRestrains);
    }
}
