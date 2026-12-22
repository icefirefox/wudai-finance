package com.wudaifinance.message.repository;

import com.wudaifinance.message.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    long countByUserIdAndInInboxTrueAndReadAtIsNull(Long userId);

    Page<Message> findByUserIdAndInInboxTrueOrderByIdDesc(Long userId, Pageable page);

    @Transactional
    @Modifying
    @Query("update Message m set m.readAt = :now where m.userId = :userId and m.readAt is null and m.id = :id")
    int markRead(Long userId, Long id, Instant now);

    @Transactional
    @Modifying
    @Query("update Message m set m.readAt = :now where m.userId = :userId and m.readAt is null")
    int markAllRead(Long userId, Instant now);

    @Query(value = """
            select * from message where email_status = 'PENDING' and email_next_attempt <= now()
            order by email_next_attempt limit 20 for update skip locked""", nativeQuery = true)
    List<Message> claimEmails();
}
