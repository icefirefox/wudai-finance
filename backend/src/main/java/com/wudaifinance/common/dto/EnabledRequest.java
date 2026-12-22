package com.wudaifinance.common.dto;

import jakarta.validation.constraints.NotNull;

public record EnabledRequest(@NotNull(message = "缺少 enabled") Boolean enabled) {
}
