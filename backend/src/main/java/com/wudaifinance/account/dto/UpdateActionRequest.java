package com.wudaifinance.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 权限码创建后不可修改，因为代码按它检查。 */
public record UpdateActionRequest(@NotBlank @Size(max = 50) String name) {
}
