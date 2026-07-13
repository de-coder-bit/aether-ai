package com.aetherai.agent;

import com.aetherai.admin.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;

/**
 * FUNCTION-CALLING REGISTRATION
 * -----------------------------
 * Each @Tool method below is introspected by Spring AI and shipped to the LLM
 * as a JSON-schema tool definition (name, description, typed parameters).
 * When the model decides the user's intent requires an action, it responds
 * with a tool_call instead of text; Spring AI then reflectively invokes the
 * matching Java method here, appends the return value to the conversation,
 * and asks the model to produce the final natural-language answer.
 *
 * The @Tool descriptions are therefore *behavioral contracts* — they are the
 * only signal the model has for when to invoke an action, so keep them
 * explicit and conservative.
 */
@Component
public class BusinessTools {

    private static final Logger log = LoggerFactory.getLogger(BusinessTools.class);

    private final AuditService audit;

    public BusinessTools(AuditService audit) {
        this.audit = audit;
    }

    @Tool(description = """
            Process a refund for a customer order. Use ONLY when the user explicitly
            asks for their money back AND provides an order id. Never guess order ids.""")
    public String processRefund(
            @ToolParam(description = "The order identifier, e.g. ORD-1042") String orderId) {
        log.info("[TOOL] processRefund invoked for order {}", orderId);
        String reference = "RF-" + ThreadLocalRandom.current().nextInt(10_000, 99_999);
        // Mock integration point: replace with payments-service client in production.
        audit.record("agent", "REFUND_PROCESSED", orderId, "Autonomous refund, ref " + reference);
        return "Refund approved for order %s. Reference %s, settles in 3-5 business days."
                .formatted(orderId, reference);
    }

    @Tool(description = """
            Create a support ticket when the user reports a problem that cannot be
            resolved conversationally. Priority must be LOW, MEDIUM or HIGH.""")
    public String createSupportTicket(
            @ToolParam(description = "One-line summary of the issue") String issue,
            @ToolParam(description = "Ticket priority: LOW, MEDIUM or HIGH") String priority) {
        log.info("[TOOL] createSupportTicket invoked: '{}' ({})", issue, priority);
        String ticketId = "TCK-" + ThreadLocalRandom.current().nextInt(10_000, 99_999);
        audit.record("agent", "TICKET_CREATED", ticketId, priority + " :: " + issue);
        return "Support ticket %s created with priority %s.".formatted(ticketId, priority);
    }
}
