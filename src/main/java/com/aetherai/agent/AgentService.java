package com.aetherai.agent;

import com.aetherai.admin.ConversationLog;
import com.aetherai.admin.ConversationLogRepository;
import com.aetherai.exception.LlmServiceException;
import com.aetherai.rag.PromptTemplates;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Autonomous workflow executor. `.tools(businessTools)` registers every @Tool
 * method on BusinessTools for this call; Spring AI runs the full
 * decide -> invoke -> observe -> answer loop transparently, so the LLM can
 * chain a refund or ticket action into its reply without any manual routing.
 */
@Service
public class AgentService {

    private static final Logger log = LoggerFactory.getLogger(AgentService.class);

    private final ChatClient chatClient;
    private final BusinessTools businessTools;
    private final ConversationLogRepository logs;

    public AgentService(ChatClient chatClient, BusinessTools businessTools,
                        ConversationLogRepository logs) {
        this.chatClient = chatClient;
        this.businessTools = businessTools;
        this.logs = logs;
    }

    public AgentResponse execute(String username, AgentRequest request) {
        long start = System.currentTimeMillis();
        String result;
        try {
            result = chatClient.prompt()
                    .system(PromptTemplates.AGENT_SYSTEM)
                    .user(request.instruction())
                    .tools(businessTools)   // <-- function-calling registration for this exchange
                    .call()
                    .content();
        } catch (Exception e) {
            throw new LlmServiceException("Agent execution failed or timed out", e);
        }
        long latency = System.currentTimeMillis() - start;
        logs.save(new ConversationLog(username, UUID.randomUUID().toString(), "AGENT",
                request.instruction(), result, "", latency));
        log.info("Agent completed for '{}' in {} ms", username, latency);
        return new AgentResponse(result, latency);
    }
}
