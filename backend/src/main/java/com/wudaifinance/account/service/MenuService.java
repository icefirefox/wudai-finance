package com.wudaifinance.account.service;

import com.wudaifinance.account.dto.ActionResponse;
import com.wudaifinance.account.dto.CreateActionRequest;
import com.wudaifinance.account.dto.MenuItem;
import com.wudaifinance.account.dto.MenuRequest;
import com.wudaifinance.account.dto.MenuResponse;
import com.wudaifinance.account.dto.UpdateActionRequest;
import com.wudaifinance.account.entity.Action;
import com.wudaifinance.account.entity.Menu;
import com.wudaifinance.account.model.MenuArea;
import com.wudaifinance.account.repository.ActionRepository;
import com.wudaifinance.account.repository.MenuRepository;
import com.wudaifinance.account.repository.RoleRepository;
import com.wudaifinance.account.security.Roles;
import com.wudaifinance.common.exception.ConflictException;
import com.wudaifinance.common.exception.InvalidRequestException;
import com.wudaifinance.common.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 菜单与菜单下的操作。 */
@Service
public class MenuService {

    private static final Logger audit = LoggerFactory.getLogger("com.wudaifinance.audit");
    private static final String MENU_PAGE = "/admin/menus";

    private final MenuRepository menus;
    private final ActionRepository actions;
    private final RoleRepository roles;
    private final CurrentUserService currentUser;

    public MenuService(MenuRepository menus, ActionRepository actions, RoleRepository roles, CurrentUserService currentUser) {
        this.menus = menus;
        this.actions = actions;
        this.roles = roles;
        this.currentUser = currentUser;
    }

    /** 拥有菜单下任意一项操作即可看到该菜单；目录在有可见子菜单时显示。 */
    @Transactional(readOnly = true)
    public List<MenuItem> visibleTo(Collection<String> actionCodes, MenuArea area) {
        Set<String> held = new HashSet<>(actionCodes);
        Set<Long> allowed = actions.findAll().stream().filter(a -> held.contains(a.getCode())).map(Action::getMenuId).collect(Collectors.toSet());
        List<Menu> all = menus.findAllByOrderBySortOrderAscIdAsc().stream().filter(m -> m.isVisible() && m.getArea() == area).toList();
        return all.stream().filter(m -> m.getParentId() == null).map(m -> new MenuItem(m.getId(), m.getName(), m.getPath(), m.getIcon(),
                        all.stream().filter(c -> m.getId().equals(c.getParentId()) && c.getPath() != null && allowed.contains(c.getId()))
                                .map(c -> new MenuItem(c.getId(), c.getName(), c.getPath(), c.getIcon(), List.of())).toList()))
                .filter(m -> m.path() == null ? !m.children().isEmpty() : allowed.contains(m.id())).toList();
    }

    @Transactional(readOnly = true)
    public List<MenuResponse> tree() {
        List<Menu> all = menus.findAllByOrderBySortOrderAscIdAsc();
        Map<Long, List<ActionResponse>> byMenu = actions.findAllByOrderByIdAsc().stream()
                .collect(Collectors.groupingBy(Action::getMenuId, Collectors.mapping(ActionResponse::from, Collectors.toList())));
        return branch(all, byMenu, null);
    }

    private static List<MenuResponse> branch(List<Menu> all, Map<Long, List<ActionResponse>> actions, Long parentId) {
        return all.stream().filter(m -> Objects.equals(m.getParentId(), parentId))
                .map(m -> new MenuResponse(m.getId(), m.getParentId(), m.getName(), m.getArea(), m.getPath(), m.getIcon(), m.getSortOrder(), m.isVisible(), m.isBuiltin(),
                        actions.getOrDefault(m.getId(), List.of()), branch(all, actions, m.getId()))).toList();
    }

    @Transactional
    public void create(MenuRequest r) {
        Menu m = new Menu();
        apply(m, r);
        menus.save(m);
        audit.info("action=menu.create actor={} menu={} path={}", currentUser.id(), m.getId(), m.getPath());
    }

    @Transactional
    public void update(Long id, MenuRequest r) {
        Menu m = find(id);
        if (m.isBuiltin() && !Objects.equals(m.getPath(), pathOf(r))) throw new ConflictException("内置菜单的地址不能修改");
        if (MENU_PAGE.equals(m.getPath()) && !r.visible()) throw new ConflictException("菜单管理不能隐藏，否则无法再改回来");
        apply(m, r);
        audit.info("action=menu.update actor={} menu={} path={} visible={}", currentUser.id(), id, m.getPath(), m.isVisible());
    }

    @Transactional
    public void delete(Long id) {
        Menu m = find(id);
        if (m.isBuiltin()) throw new ConflictException("内置菜单不能删除，可以改为隐藏");
        if (menus.existsByParentId(id)) throw new ConflictException("请先移走或删除下级菜单");
        if (actions.existsByMenuId(id)) throw new ConflictException("请先删除菜单下的操作");
        menus.delete(m);
        audit.info("action=menu.delete actor={} menu={}", currentUser.id(), id);
    }

    /** 新操作自动授予 ADMIN，其他角色需要另行勾选。 */
    @Transactional
    public void addAction(Long menuId, CreateActionRequest r) {
        if (find(menuId).getPath() == null) throw new InvalidRequestException("目录下不能添加操作，请添加到具体菜单");
        if (actions.existsByCode(r.code())) throw new ConflictException("操作已存在：" + r.code());
        Action a = actions.save(new Action(menuId, r.code(), r.name().trim()));
        roles.findByCode(Roles.ADMIN).orElseThrow().getActions().add(a);
        audit.info("action=action.create actor={} code={} menu={}", currentUser.id(), a.getCode(), menuId);
    }

    @Transactional
    public void renameAction(Long id, UpdateActionRequest r) {
        findAction(id).setName(r.name().trim());
    }

    /** 同时从所有角色中移除。 */
    @Transactional
    public void deleteAction(Long id) {
        Action a = findAction(id);
        if (a.isBuiltin()) throw new ConflictException("内置操作不能删除");
        roles.findByActionsId(id).forEach(role -> role.getActions().remove(a));
        actions.delete(a);
        audit.info("action=action.delete actor={} code={}", currentUser.id(), a.getCode());
    }

    private void apply(Menu m, MenuRequest r) {
        String path = pathOf(r);
        if (r.parentId() != null) {
            Menu parent = find(r.parentId());
            if (path == null) throw new InvalidRequestException("目录只能放在第一级");
            if (parent.getPath() != null) throw new InvalidRequestException("上级必须是目录");
            if (parent.getArea() != r.area()) throw new InvalidRequestException("上级目录不在同一界面");
        }
        if (m.getId() != null && m.getArea() != r.area()) throw new ConflictException("创建后不能更换所属界面");
        if (path != null && path.startsWith("/") && path.startsWith("/admin/") != (r.area() == MenuArea.ADMIN)) {
            throw new InvalidRequestException("后台页面的地址须以 /admin/ 开头，用户端页面不能");
        }
        if (path == null && m.getId() != null && actions.existsByMenuId(m.getId())) throw new ConflictException("菜单下有操作，不能改为目录");
        if (path != null && m.getId() != null && menus.existsByParentId(m.getId())) throw new ConflictException("目录下有菜单，不能填写地址");
        if (path != null && menus.findByPath(path).filter(x -> !x.getId().equals(m.getId())).isPresent()) throw new ConflictException("地址已被其他菜单使用");
        m.setParentId(r.parentId());
        m.setName(r.name().trim());
        m.setPath(path);
        m.setArea(r.area());
        m.setIcon(r.icon() == null || r.icon().isBlank() ? null : r.icon());
        m.setSortOrder(r.sortOrder());
        m.setVisible(r.visible());
    }

    private static String pathOf(MenuRequest r) {
        return r.path() == null || r.path().isBlank() ? null : r.path();
    }

    private Menu find(Long id) {
        return menus.findById(id).orElseThrow(() -> new NotFoundException("菜单不存在"));
    }

    private Action findAction(Long id) {
        return actions.findById(id).orElseThrow(() -> new NotFoundException("操作不存在"));
    }
}
