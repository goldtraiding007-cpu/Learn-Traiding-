package com.tradingacademy.api.offerassignment.service;

import com.tradingacademy.api.offerassignment.entity.ClientOfferAssignment;
import com.tradingacademy.api.offerassignment.repository.ClientOfferAssignmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OfferAssignmentActivationService {

    private final ClientOfferAssignmentRepository assignments;

    public OfferAssignmentActivationService(
            ClientOfferAssignmentRepository assignments
    ) {
        this.assignments = assignments;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void activatePending(
            UUID lockedClientId,
            Instant activationTime
    ) {
        List<ClientOfferAssignment> pending = assignments
                .findByClient_IdAndActivatedAtIsNull(lockedClientId);

        for (ClientOfferAssignment assignment : pending) {
            assignment.activate(activationTime);
        }

        assignments.flush();
    }
}