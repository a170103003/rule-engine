package com.mitac.rule_engine.application;

import com.mitac.rule_engine.domain.model.ErcDecision;
import com.mitac.rule_engine.domain.model.InRestraint;
import com.mitac.rule_engine.domain.service.InServiceDecisionDomainService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application use case: evaluate inbound-service (入境) ERC decision.
 * Orchestrates input mapping and delegates to the domain service.
 */
@Service
public class InServiceDecisionUseCase {

    private final InServiceDecisionDomainService domainService;

    public InServiceDecisionUseCase(InServiceDecisionDomainService domainService) {
        this.domainService = domainService;
    }

    public ErcDecision execute(String entryRcode,
                               String entryResult,
                               String applicantType,
                               String accurateRcode,
                               List<InRestraint> accurateRestrains,
                               boolean enable2z) {
        return domainService.evaluate(
                entryRcode, entryResult, applicantType,
                accurateRcode, accurateRestrains, enable2z);
    }
}
