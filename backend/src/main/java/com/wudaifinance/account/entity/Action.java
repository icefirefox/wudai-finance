package com.wudaifinance.account.entity;

import jakarta.persistence.*;

/** 菜单下的一项操作，code 即代码中 hasAuthority 检查的权限码。内置操作由迁移写入，不能删除。 */
@Entity
@Table(name = "app_action")
public class Action {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private Long menuId;

    @Column(updatable = false)
    private String code;

    private String name;

    @Column(updatable = false)
    private boolean builtin;

    protected Action() {
    }

    public Action(Long menuId, String code, String name) {
        this.menuId = menuId;
        this.code = code;
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public Long getMenuId() {
        return menuId;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isBuiltin() {
        return builtin;
    }
}
