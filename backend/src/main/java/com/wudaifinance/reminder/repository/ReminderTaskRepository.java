package com.wudaifinance.reminder.repository;

import com.wudaifinance.reminder.entity.ReminderTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ReminderTaskRepository extends JpaRepository<ReminderTask, Long> {
    long countByEnabledTrue();

    long countByUserId(Long userId);

    long countByUserIdAndEnabledTrue(Long userId);

    List<ReminderTask> findByUserIdOrderByIdAsc(Long userId);

    List<ReminderTask> findByUserIdAndEnabledTrueOrderByIdAsc(Long userId);

    Optional<ReminderTask> findByIdAndUserId(Long id, Long userId);

    @Query(value = "select * from reminder_task where enabled and next_run_at <= now() order by next_run_at limit 200 for update skip locked", nativeQuery = true)
    List<ReminderTask> claimDue();
}
