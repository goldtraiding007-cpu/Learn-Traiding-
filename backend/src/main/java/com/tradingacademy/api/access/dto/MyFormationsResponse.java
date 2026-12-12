package com.tradingacademy.api.access.dto;

import java.time.Instant;
import java.util.List;

public record MyFormationsResponse(

        Instant evaluatedAt,
        int expiringSoonThresholdDays,
        List<MyFormationResponse> formations

) {
}