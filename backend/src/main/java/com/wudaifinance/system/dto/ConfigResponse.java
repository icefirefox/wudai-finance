package com.wudaifinance.system.dto;

/** 前端启动时需要的公开配置。 */
public record ConfigResponse(boolean demo, boolean aiEnabled, boolean mailEnabled, int freeTasks, int proTasks) {
}
