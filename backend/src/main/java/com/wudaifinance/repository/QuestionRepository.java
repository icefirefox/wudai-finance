package com.wudaifinance.repository;

import com.wudaifinance.entity.Question;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    Page<Question> findByUserIdOrderByIdDesc(Long userId, Pageable page);

    Page<Question> findByStatusOrderByIdAsc(Question.Status status, Pageable page);

    long countByUserIdAndCreatedAtAfter(Long userId, Instant since);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Question q where q.id = :id")
    Optional<Question> lockById(Long id);

    /** 已回复的问题不再改动草稿。 */
    @Transactional
    @Modifying
    @Query("update Question q set q.aiDraft = :draft where q.id = :id and q.status = com.wudaifinance.entity.Question.Status.OPEN")
    int saveDraft(Long id, String draft);
}
