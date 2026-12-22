package com.wudaifinance.controller;

import com.wudaifinance.dto.MessageResponse;
import com.wudaifinance.dto.PageResponse;
import com.wudaifinance.security.Permissions;
import com.wudaifinance.service.MessageService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "站内消息")
@RestController
@RequestMapping("/api/messages")
@PreAuthorize("hasAuthority('" + Permissions.MESSAGE_READ + "')")
public class MessageController {
    private final MessageService messages;

    public MessageController(MessageService messages) {
        this.messages = messages;
    }

    @GetMapping
    public PageResponse<MessageResponse> list(@ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return PageResponse.from(messages.listMine(pageable));
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@PathVariable Long id) {
        messages.markRead(id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readAll() {
        messages.markAllRead();
    }
}
