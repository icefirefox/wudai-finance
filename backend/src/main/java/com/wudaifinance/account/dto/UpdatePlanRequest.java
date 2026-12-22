package com.wudaifinance.account.dto;

import com.wudaifinance.account.api.Plan;
import jakarta.validation.constraints.*;

import java.time.Instant;

public record UpdatePlanRequest(
        @NotNull(message = "请选择套餐") Plan plan,
        @Future(message = "到期时间应晚于现在") Instant expiresAt,
        @Min(value = 0, message = "额外额度不能为负") @Max(value = 1000, message = "额外额度过大") int extraTaskQuota) {
}
