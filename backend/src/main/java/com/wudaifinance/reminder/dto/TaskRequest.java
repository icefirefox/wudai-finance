package com.wudaifinance.reminder.dto;

import com.wudaifinance.reminder.model.Schedule;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalTime;

public record TaskRequest(
        @NotBlank(message = "请填写标题") @Size(max = 100, message = "标题过长") String title,
        @NotBlank(message = "请填写关心的问题") @Size(max = 1000, message = "问题不能超过 1000 字") String question,
        Long instrumentId,
        @NotNull(message = "请选择频率") Schedule.Frequency frequency,
        @NotNull(message = "请选择时间") LocalTime runTime,
        @Min(value = 1, message = "星期不正确") @Max(value = 7, message = "星期不正确") Integer dayOfWeek,
        LocalDate runDate,
        @NotBlank(message = "请选择时区") String timeZone,
        boolean viaEmail, boolean viaInbox) {
}
