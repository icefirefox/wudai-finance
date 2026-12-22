package com.wudaifinance.question.service;

import com.wudaifinance.account.api.Account;
import com.wudaifinance.account.api.Accounts;
import com.wudaifinance.account.api.CurrentUser;
import com.wudaifinance.common.dto.DraftResponse;
import com.wudaifinance.common.exception.ConflictException;
import com.wudaifinance.common.exception.NotFoundException;
import com.wudaifinance.common.exception.TooManyRequestsException;
import com.wudaifinance.common.util.Texts;
import com.wudaifinance.common.util.TimeZones;
import com.wudaifinance.market.api.Instruments;
import com.wudaifinance.message.api.MessageKind;
import com.wudaifinance.message.api.MessageSender;
import com.wudaifinance.question.api.QuestionStats;
import com.wudaifinance.question.config.QuestionProperties;
import com.wudaifinance.question.dto.AdminQuestionResponse;
import com.wudaifinance.question.dto.AnswerQuestionRequest;
import com.wudaifinance.question.dto.AskQuestionRequest;
import com.wudaifinance.question.dto.QuestionResponse;
import com.wudaifinance.question.entity.Question;
import com.wudaifinance.question.model.QuestionStatus;
import com.wudaifinance.question.repository.QuestionRepository;
import com.wudaifinance.research.api.Research;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

/** 用户提问先进后台，由运营参考 AI 草稿整理后回复，不会自动把 AI 内容发给用户。 */
@Service
public class QuestionService implements QuestionStats {
    private final QuestionRepository questions;
    private final Instruments instruments;
    private final Accounts accounts;
    private final CurrentUser currentUser;
    private final Research research;
    private final MessageSender messages;
    private final QuestionProperties props;

    public QuestionService(QuestionRepository questions, Instruments instruments, Accounts accounts, CurrentUser currentUser,
                           Research research, MessageSender messages, QuestionProperties props) {
        this.questions = questions;
        this.instruments = instruments;
        this.accounts = accounts;
        this.currentUser = currentUser;
        this.research = research;
        this.messages = messages;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public Page<QuestionResponse> listMine(Pageable page) {
        Map<Long, String> names = instruments.labels();
        return questions.findByUserIdOrderByIdDesc(currentUser.id(), page).map(q -> new QuestionResponse(q.getId(), q.getContent(),
                name(names, q), q.getStatus(), q.getAnswer(), q.getCreatedAt(), q.getAnsweredAt()));
    }

    @Transactional
    public void ask(AskQuestionRequest r) {
        Long userId = currentUser.id();
        accounts.lock(userId);
        int limit = props.dailyLimit();
        if (questions.countByUserIdAndCreatedAtAfter(userId, Instant.now().minus(Duration.ofDays(1))) >= limit) {
            throw new TooManyRequestsException("24 小时内最多提交 " + limit + " 个问题");
        }
        if (r.instrumentId() != null) instruments.require(r.instrumentId());
        Question q = new Question();
        q.setUserId(userId);
        q.setContent(r.content().trim());
        q.setInstrumentId(r.instrumentId());
        questions.save(q);
    }

    @Transactional(readOnly = true)
    public Page<AdminQuestionResponse> queue(QuestionStatus status, Pageable page) {
        Map<Long, String> names = instruments.labels();
        Page<Question> list = questions.findByStatusOrderByIdAsc(status, page);
        Map<Long, Account> owners = accounts.findAll(list.stream().map(Question::getUserId).distinct().toList());
        return list.map(q -> {
            Account u = owners.get(q.getUserId());
            return new AdminQuestionResponse(q.getId(), u.email(), u.displayName(), u.plan(), q.getContent(),
                    name(names, q), q.getStatus(), q.getAiDraft(), q.getAnswer(), q.getCreatedAt());
        });
    }

    /** 不开事务：生成草稿可能要一两分钟，不能一直占着数据库连接。 */
    public DraftResponse draft(Long id) {
        Question q = questions.findById(id).orElseThrow(() -> new NotFoundException("问题不存在"));
        String text = research.answer(q.getContent(), q.getInstrumentId());
        questions.saveDraft(id, text);
        return new DraftResponse(text);
    }

    @Transactional
    public void answer(Long id, AnswerQuestionRequest r) {
        Question q = questions.lockById(id).orElseThrow(() -> new NotFoundException("问题不存在"));
        if (q.getStatus() == QuestionStatus.ANSWERED) throw new ConflictException("该问题已回复");
        q.setAnswer(r.answer());
        q.setStatus(QuestionStatus.ANSWERED);
        q.setAnsweredAt(Instant.now());
        messages.deliver(q.getUserId(), MessageKind.ANSWER,
                "你的问题已回复：" + Texts.truncate(q.getContent(), 60), r.answer(), true, r.email());
    }

    @Override
    public long open() {
        return questions.countByStatus(QuestionStatus.OPEN);
    }

    @Override
    public Map<LocalDate, Long> askedPerDay(LocalDate since, ZoneId zone) {
        return TimeZones.countPerDay(questions.findCreatedSince(since.atStartOfDay(zone).toInstant()), zone);
    }

    private static String name(Map<Long, String> names, Question q) {
        return q.getInstrumentId() == null ? null : names.get(q.getInstrumentId());
    }
}
