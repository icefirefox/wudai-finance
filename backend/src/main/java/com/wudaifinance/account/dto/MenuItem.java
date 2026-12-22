package com.wudaifinance.account.dto;

import java.util.List;

/** 当前用户可见的导航项；path 为 null 时是目录。 */
public record MenuItem(Long id, String name, String path, String icon, List<MenuItem> children) {
}
