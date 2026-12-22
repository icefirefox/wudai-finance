package com.wudaifinance.controller;

import com.wudaifinance.dto.AdminQuestionResponse;
import com.wudaifinance.dto.AnswerQuestionRequest;
import com.wudaifinance.dto.DraftResponse;
import com.wudaifinance.dto.PageResponse;
import com.wudaifinance.entity.Question;
import com.wudaifinance.security.Permissions;
import com.wudaifinance.service.QuestionService;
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
    public PageResponse<AdminQuestionResponse> queue(@RequestParam(defaultValue = "OPEN") Question.Status status,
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
