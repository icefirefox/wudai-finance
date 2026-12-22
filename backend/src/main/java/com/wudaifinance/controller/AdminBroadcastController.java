package com.wudaifinance.controller;

import com.wudaifinance.dto.BroadcastRequest;
import com.wudaifinance.dto.BroadcastResponse;
import com.wudaifinance.dto.DraftResponse;
import com.wudaifinance.security.Permissions;
import com.wudaifinance.service.MessageService;
import com.wudaifinance.service.ResearchService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "后台：消息群发")
@RestController
@RequestMapping("/api/admin/broadcasts")
@PreAuthorize("hasAuthority('" + Permissions.BROADCAST_SEND + "')")
public class AdminBroadcastController {
    private final MessageService messages;
    private final ResearchService research;

    public AdminBroadcastController(MessageService messages, ResearchService research) {
        this.messages = messages;
        this.research = research;
    }

    @PostMapping("/draft")
    public DraftResponse draft() {
        return new DraftResponse(research.digest());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BroadcastResponse send(@Valid @RequestBody BroadcastRequest request) {
        return new BroadcastResponse(messages.broadcast(request.title().trim(), request.body(), request.proOnly(), request.email()));
    }
}
