package com.wudaifinance.broadcast.dto;

import jakarta.validation.constraints.*;

public record BroadcastRequest(
        @NotBlank(message = "请填写标题") @Size(max = 200, message = "标题过长") String title,
        @NotBlank(message = "请填写正文") @Size(max = 20000, message = "正文过长") String body,
        boolean proOnly, boolean email) {
}
