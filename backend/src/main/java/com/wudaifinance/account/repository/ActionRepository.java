package com.wudaifinance.account.repository;

import com.wudaifinance.account.entity.Action;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ActionRepository extends JpaRepository<Action, Long> {

    List<Action> findByCodeIn(Collection<String> codes);

    List<Action> findAllByOrderByIdAsc();

    boolean existsByCode(String code);

    boolean existsByMenuId(Long menuId);
}
