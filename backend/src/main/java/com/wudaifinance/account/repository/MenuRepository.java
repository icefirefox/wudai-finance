package com.wudaifinance.account.repository;

import com.wudaifinance.account.entity.Menu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MenuRepository extends JpaRepository<Menu, Long> {

    List<Menu> findAllByOrderBySortOrderAscIdAsc();

    Optional<Menu> findByPath(String path);

    boolean existsByParentId(Long parentId);
}
