package com.wudaifinance.account.dto;

import com.wudaifinance.account.model.MenuArea;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** path 留空表示目录。 */
public record MenuRequest(
        Long parentId,
        @NotBlank @Size(max = 50) String name,
        @Size(max = 500) @Pattern(regexp = "|/[A-Za-z0-9/_-]*|https://\\S+", message = "须以 / 或 https:// 开头") String path,
        @NotNull MenuArea area,
        @Size(max = 50) @Pattern(regexp = "[A-Za-z0-9]*", message = "图标名称不正确") String icon,
        @NotNull Integer sortOrder,
        @NotNull Boolean visible
) {
}
