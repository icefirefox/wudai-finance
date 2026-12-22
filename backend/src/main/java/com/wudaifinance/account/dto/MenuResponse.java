package com.wudaifinance.account.dto;

import com.wudaifinance.account.model.MenuArea;
import java.util.List;

public record MenuResponse(Long id, Long parentId, String name, MenuArea area, String path, String icon, int sortOrder, boolean visible, boolean builtin,
                           List<ActionResponse> actions, List<MenuResponse> children) {
}
