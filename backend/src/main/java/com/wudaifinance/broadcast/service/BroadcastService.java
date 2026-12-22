package com.wudaifinance.broadcast.service;

import com.wudaifinance.broadcast.dto.BroadcastRequest;
import com.wudaifinance.broadcast.dto.BroadcastResponse;
import com.wudaifinance.common.dto.DraftResponse;
import com.wudaifinance.message.api.MessageSender;
import com.wudaifinance.research.api.Research;
import org.springframework.stereotype.Service;

/** 群发简报：起草与发送是两步，发送前由运营者确认内容。 */
@Service
public class BroadcastService {
    private final Research research;
    private final MessageSender messages;

    public BroadcastService(Research research, MessageSender messages) {
        this.research = research;
        this.messages = messages;
    }

    public DraftResponse draft() {
        return new DraftResponse(research.digest());
    }

    public BroadcastResponse send(BroadcastRequest r) {
        return new BroadcastResponse(messages.broadcast(r.title().trim(), r.body(), r.proOnly(), r.email()));
    }
}
