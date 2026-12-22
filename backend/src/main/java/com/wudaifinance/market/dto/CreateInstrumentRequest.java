package com.wudaifinance.market.dto;

import jakarta.validation.constraints.*;

public record CreateInstrumentRequest(
        @NotBlank(message = "请填写代码") @Pattern(regexp = "[A-Za-z0-9.:/_-]{1,24}", message = "代码格式不正确") String symbol,
        @NotNull(message = "交易所格式不正确") @Pattern(regexp = "[A-Za-z0-9 ]{0,24}", message = "交易所格式不正确") String exchange,
        @NotBlank(message = "请填写名称") @Size(max = 120, message = "名称过长") String name,
        @NotNull(message = "币种格式不正确") @Size(max = 8, message = "币种过长") String currency) {
}
