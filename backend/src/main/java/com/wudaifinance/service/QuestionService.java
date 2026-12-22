package com.wudaifinance.service;

import com.wudaifinance.config.properties.AppProperties;
import com.wudaifinance.dto.*;
import com.wudaifinance.entity.AppUser;
import com.wudaifinance.entity.Instrument;
import com.wudaifinance.entity.Message;
import com.wudaifinance.entity.Question;
import com.wudaifinance.exception.*;
import com.wudaifinance.repository.AppUserRepository;
import com.wudaifinance.repository.InstrumentRepository;
import com.wudaifinance.repository.QuestionRepository;
import com.wudaifinance.util.Texts;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 用户提问先进后台，由运营参考 AI 草稿整理后回复，不会自动把 AI 内容发给用户。 */
@Service
public class QuestionService {
    private final QuestionRepository questions;
    private final InstrumentRepository instruments;
    private final MarketService market;
    private final AppUserRepository users;
    private final CurrentUserService currentUser;
    private final ResearchService research;
    private final MessageService messages;
    private final AppProperties props;

    public QuestionService(QuestionRepository questions, InstrumentRepository instruments, MarketService market,
                           AppUserRepository users, CurrentUserService currentUser, ResearchService research,
                           MessageService messages, AppProperties props) {
        this.questions = questions;
        this.instruments = instruments;
        this.market = market;
        this.users = users;
        this.currentUser = currentUser;
        this.research = research;
        this.messages = messages;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public Page<QuestionResponse> listMine(Pageable page) {
        Map<Long, String> names = names();
        return questions.findByUserIdOrderByIdDesc(currentUser.currentUserId(), page).map(q -> new QuestionResponse(q.getId(), q.getContent(),
                name(names, q), q.getStatus(), q.getAnswer(), q.getCreatedAt(), q.getAnsweredAt()));
    }

    @Transactional
    public void ask(AskQuestionRequest r) {
        Long userId = currentUser.currentUserId();
        users.lockById(userId).orElseThrow();
        int limit = props.quota().questionsPerDay();
        if (questions.countByUserIdAndCreatedAtAfter(userId, Instant.now().minus(Duration.ofDays(1))) >= limit) {
            throw new TooManyRequestsException("24 小时内最多提交 " + limit + " 个问题");
        }
        if (r.instrumentId() != null) market.get(r.instrumentId());
        Question q = new Question();
        q.setUserId(userId);
        q.setContent(r.content().trim());
        q.setInstrumentId(r.instrumentId());
        questions.save(q);
    }

    @Transactional(readOnly = true)
    public Page<AdminQuestionResponse> queue(Question.Status status, Pageable page) {
        Map<Long, String> names = names();
        Page<Question> list = questions.findByStatusOrderByIdAsc(status, page);
        Map<Long, AppUser> owners = users.findAllById(list.stream().map(Question::getUserId).distinct().toList()).stream()
                .collect(Collectors.toMap(AppUser::getId, Function.identity()));
        return list.map(q -> {
            AppUser u = owners.get(q.getUserId());
            return new AdminQuestionResponse(q.getId(), u.getEmail(), u.getDisplayName(), u.effectivePlan(Instant.now()), q.getContent(),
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
        if (q.getStatus() == Question.Status.ANSWERED) throw new ConflictException("该问题已回复");
        q.setAnswer(r.answer());
        q.setStatus(Question.Status.ANSWERED);
        q.setAnsweredAt(Instant.now());
        messages.deliver(users.findById(q.getUserId()).orElseThrow(), Message.Kind.ANSWER,
                "你的问题已回复：" + Texts.truncate(q.getContent(), 60), r.answer(), true, r.email());
    }

    private static String name(Map<Long, String> names, Question q) {
        return q.getInstrumentId() == null ? null : names.get(q.getInstrumentId());
    }

    private Map<Long, String> names() {
        return instruments.findAll().stream().collect(Collectors.toMap(Instrument::getId, i -> i.getSymbol() + " " + i.getName()));
    }
}
