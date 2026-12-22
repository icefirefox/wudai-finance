package com.wudaifinance.broadcast.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.broadcast.dto.BroadcastRequest;
import com.wudaifinance.broadcast.dto.BroadcastResponse;
import com.wudaifinance.broadcast.service.BroadcastService;
import com.wudaifinance.common.dto.DraftResponse;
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
    private final BroadcastService broadcasts;

    public AdminBroadcastController(BroadcastService broadcasts) {
        this.broadcasts = broadcasts;
    }

    @PostMapping("/draft")
    public DraftResponse draft() {
        return broadcasts.draft();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BroadcastResponse send(@Valid @RequestBody BroadcastRequest request) {
        return broadcasts.send(request);
    }
}
