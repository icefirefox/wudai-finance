package com.wudaifinance.account.repository;

import com.wudaifinance.account.api.Accounts;
import com.wudaifinance.account.entity.AppUser;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** 邮箱统一以小写保存，查询前先规范化。 */
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<AppUser> findByUnsubscribeToken(String token);

    /** 一次查出角色和操作，每个请求鉴权时使用。 */
    @EntityGraph(attributePaths = {"roles", "roles.actions"})
    Optional<AppUser> findWithRolesById(Long id);

    long countByRolesCodeAndEnabledTrue(String roleCode);

    boolean existsByRolesCode(String roleCode);

    /** 锁住用户行，用于串行化同一用户的额度检查。 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AppUser u where u.id = :id")
    Optional<AppUser> lockById(Long id);

    @Query("select u.id from AppUser u where u.plan = com.wudaifinance.account.api.Plan.PRO and u.planExpiresAt <= :now")
    List<Long> findExpired(Instant now);

    @Query("""
            select new com.wudaifinance.account.api.Accounts$BroadcastTarget(u.id, u.emailVerified and u.digestOptIn) from AppUser u
            where :proOnly = false or (u.plan = com.wudaifinance.account.api.Plan.PRO and (u.planExpiresAt is null or u.planExpiresAt > :now))""")
    List<Accounts.BroadcastTarget> findBroadcastTargets(boolean proOnly, Instant now);

    @Query("select count(u) from AppUser u where u.plan = com.wudaifinance.account.api.Plan.PRO and (u.planExpiresAt is null or u.planExpiresAt > :now)")
    long countPaid(Instant now);

    @Query("select u.createdAt from AppUser u where u.createdAt >= :since")
    List<Instant> findCreatedSince(Instant since);

    Page<AppUser> findByEmailContaining(String email, Pageable pageable);
}
