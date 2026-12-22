package com.wudaifinance.question.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.common.dto.PageResponse;
import com.wudaifinance.question.dto.AskQuestionRequest;
import com.wudaifinance.question.dto.QuestionResponse;
import com.wudaifinance.question.service.QuestionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "提问")
@RestController
@RequestMapping("/api/questions")
@PreAuthorize("hasAuthority('" + Permissions.QUESTION_ASK + "')")
public class QuestionController {
    private final QuestionService questions;

    public QuestionController(QuestionService questions) {
        this.questions = questions;
    }

    @GetMapping
    public PageResponse<QuestionResponse> list(@ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return PageResponse.from(questions.listMine(pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void ask(@Valid @RequestBody AskQuestionRequest request) {
        questions.ask(request);
    }
}
