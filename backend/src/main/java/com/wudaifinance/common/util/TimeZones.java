package com.wudaifinance.common.util;

import com.wudaifinance.common.exception.InvalidRequestException;
import java.time.ZoneId;

public final class TimeZones {

    private TimeZones() {
    }

    public static String requireValid(String zone) {
        try {
            return ZoneId.of(zone).getId();
        } catch (RuntimeException e) {
            throw new InvalidRequestException("时区不正确");
        }
    }
}
