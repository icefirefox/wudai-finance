package com.wudaifinance.question.repository;

import com.wudaifinance.question.entity.Question;
import com.wudaifinance.question.model.QuestionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    Page<Question> findByUserIdOrderByIdDesc(Long userId, Pageable page);

    Page<Question> findByStatusOrderByIdAsc(QuestionStatus status, Pageable page);

    long countByStatus(QuestionStatus status);

    @Query("select q.createdAt from Question q where q.createdAt >= :since")
    List<Instant> findCreatedSince(Instant since);

    long countByUserIdAndCreatedAtAfter(Long userId, Instant since);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Question q where q.id = :id")
    Optional<Question> lockById(Long id);

    /** 已回复的问题不再改动草稿。 */
    @Transactional
    @Modifying
    @Query("update Question q set q.aiDraft = :draft where q.id = :id and q.status = com.wudaifinance.question.model.QuestionStatus.OPEN")
    int saveDraft(Long id, String draft);
}
