package com.wudaifinance.question.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.common.dto.DraftResponse;
import com.wudaifinance.common.dto.PageResponse;
import com.wudaifinance.question.dto.AdminQuestionResponse;
import com.wudaifinance.question.dto.AnswerQuestionRequest;
import com.wudaifinance.question.model.QuestionStatus;
import com.wudaifinance.question.service.QuestionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "后台：提问处理")
@RestController
@RequestMapping("/api/admin/questions")
@PreAuthorize("hasAuthority('" + Permissions.QUESTION_ANSWER + "')")
public class AdminQuestionController {
    private final QuestionService questions;

    public AdminQuestionController(QuestionService questions) {
        this.questions = questions;
    }

    @GetMapping
    public PageResponse<AdminQuestionResponse> queue(@RequestParam(defaultValue = "OPEN") QuestionStatus status,
                                                     @ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return PageResponse.from(questions.queue(status, pageable));
    }

    @PostMapping("/{id}/draft")
    public DraftResponse draft(@PathVariable Long id) {
        return questions.draft(id);
    }

    @PostMapping("/{id}/answer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void answer(@PathVariable Long id, @Valid @RequestBody AnswerQuestionRequest request) {
        questions.answer(id, request);
    }
}
