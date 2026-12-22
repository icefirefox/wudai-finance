package com.wudaifinance.account.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface Accounts {

    Account get(Long id);

    Map<Long, Account> findAll(Collection<Long> ids);

    /** 锁住用户直到当前事务结束，用于串行化同一用户的额度检查。必须在事务中调用。 */
    Account lock(Long id);

    /** 群发对象；proOnly 为 true 时只含付费未到期的用户。 */
    List<BroadcastTarget> broadcastTargets(boolean proOnly);

    /** acceptsEmail 表示邮箱已验证且订阅了简报。 */
    record BroadcastTarget(Long userId, boolean acceptsEmail) {
    }
}
