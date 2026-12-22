package com.wudaifinance.market.dto;

import com.wudaifinance.market.entity.Instrument;
import java.time.Instant;

public record InstrumentAdminResponse(Long id, String symbol, String exchange, String name, String provider,
                                      Instant syncedAt, String syncError) {

    public static InstrumentAdminResponse from(Instrument i) {
        return new InstrumentAdminResponse(i.getId(), i.getSymbol(), i.getExchange(), i.getName(), i.getProvider(),
                i.getSyncedAt(), i.getSyncError());
    }
}
