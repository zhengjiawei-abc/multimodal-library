package com.library.controller;

import com.library.dto.AgentRequest;
import com.library.dto.AgentResponse;
import com.library.service.AgentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 多模态智能体（Agent）控制器
 * 统一入口：接收文本 + 可选封面图，返回回答 + 图书卡片 + 关系子图
 */
@RestController
@RequestMapping("/agent")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AgentController {

    private final AgentService agentService;

    @PostMapping("/chat")
    public AgentResponse chat(@RequestBody AgentRequest request) {
        return agentService.handle(request);
    }
}
