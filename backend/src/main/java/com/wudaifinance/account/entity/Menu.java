package com.wudaifinance.account.entity;

import jakarta.persistence.*;

/** 导航菜单，最多两级。path 为空表示目录；以 / 开头是站内页面；以 https:// 开头是外部链接。 */
@Entity
@Table(name = "app_menu")
public class Menu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long parentId;

    private String name;

    private String path;

    private int sortOrder;

    private boolean visible = true;

    @Column(updatable = false)
    private boolean builtin;

    public Long getId() {
        return id;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public boolean isBuiltin() {
        return builtin;
    }
}
