package com.wudaifinance.account.repository;

import com.wudaifinance.account.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByCode(String code);

    List<Role> findByCodeIn(Collection<String> codes);

    List<Role> findByActionsId(Long actionId);

    boolean existsByCode(String code);

    List<Role> findAllByOrderByCodeAsc();
}
