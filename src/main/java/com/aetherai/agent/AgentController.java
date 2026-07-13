package com.aetherai.agent;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Natural-language automation endpoint (ANALYST/ADMIN — agents mutate business state). */
@RestController
@RequestMapping("/api/v1/agent")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @PostMapping("/execute")
    public ResponseEntity<AgentResponse> execute(@Valid @RequestBody AgentRequest request,
                                                 Authentication auth) {
        return ResponseEntity.ok(agentService.execute(auth.getName(), request));
    }
}
