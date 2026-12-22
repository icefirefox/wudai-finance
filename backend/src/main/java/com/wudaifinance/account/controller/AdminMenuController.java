package com.wudaifinance.account.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.account.dto.CreateActionRequest;
import com.wudaifinance.account.dto.MenuRequest;
import com.wudaifinance.account.dto.MenuResponse;
import com.wudaifinance.account.dto.UpdateActionRequest;
import com.wudaifinance.account.service.MenuService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "后台：菜单与操作")
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAuthority('" + Permissions.MENU_MANAGE + "')")
public class AdminMenuController {

    private final MenuService menus;

    public AdminMenuController(MenuService menus) {
        this.menus = menus;
    }

    /** 角色授权页也要用到这棵树。 */
    @PreAuthorize("hasAnyAuthority('" + Permissions.MENU_READ + "', '" + Permissions.ROLE_READ + "')")
    @GetMapping("/menus")
    public List<MenuResponse> tree() {
        return menus.tree();
    }

    @PostMapping("/menus")
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@Valid @RequestBody MenuRequest request) {
        menus.create(request);
    }

    @PutMapping("/menus/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable Long id, @Valid @RequestBody MenuRequest request) {
        menus.update(id, request);
    }

    @DeleteMapping("/menus/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        menus.delete(id);
    }

    @PostMapping("/menus/{id}/actions")
    @ResponseStatus(HttpStatus.CREATED)
    public void addAction(@PathVariable Long id, @Valid @RequestBody CreateActionRequest request) {
        menus.addAction(id, request);
    }

    @PutMapping("/actions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void renameAction(@PathVariable Long id, @Valid @RequestBody UpdateActionRequest request) {
        menus.renameAction(id, request);
    }

    @DeleteMapping("/actions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAction(@PathVariable Long id) {
        menus.deleteAction(id);
    }
}
