package com.wudaifinance.account.dto;

import java.util.List;

public record MenuResponse(Long id, Long parentId, String name, String path, int sortOrder, boolean visible, boolean builtin,
                           List<ActionResponse> actions, List<MenuResponse> children) {
}
