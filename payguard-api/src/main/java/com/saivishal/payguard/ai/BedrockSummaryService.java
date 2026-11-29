package com.saivishal.payguard.ai;

import com.saivishal.payguard.model.Payment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeClient;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseResponse;
import software.amazon.awssdk.services.bedrockruntime.model.Message;

/**
 * Generates a payment summary with Amazon Bedrock (Converse API).
 * Enabled only when app.ai.provider=bedrock. The prompt is grounded on the stored payment
 * record, and any failure falls back to the rule-based summary.
 */
@Service
@Primary
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "bedrock")
public class BedrockSummaryService implements SummaryService {

    private static final Logger log = LoggerFactory.getLogger(BedrockSummaryService.class);

    private final BedrockRuntimeClient client;
    private final RuleBasedSummaryService fallback;
    private final String modelId;

    public BedrockSummaryService(RuleBasedSummaryService fallback,
                                 @Value("${app.ai.bedrock-model-id}") String modelId) {
        this.client = BedrockRuntimeClient.create(); // default AWS region and credential chain
        this.fallback = fallback;
        this.modelId = modelId;
    }

    @Override
    public String summarize(Payment p) {
        String prompt = "You are a payments operations assistant. Using ONLY the payment record below, "
                + "write a two-sentence plain-English summary for a support agent. "
                + "Do not invent any details.\n\n"
                + "Payment record: id=" + p.getId()
                + ", customerId=" + p.getCustomerId()
                + ", amount=" + p.getAmount() + " " + p.getCurrency()
                + ", status=" + p.getStatus()
                + ", createdAt=" + p.getCreatedAt();
        try {
            ConverseResponse response = client.converse(r -> r
                    .modelId(modelId)
                    .messages(Message.builder()
                            .role(ConversationRole.USER)
                            .content(ContentBlock.fromText(prompt))
                            .build())
                    .inferenceConfig(c -> c.maxTokens(300).temperature(0.2f)));
            return response.output().message().content().get(0).text();
        } catch (RuntimeException e) {
            log.warn("Bedrock call failed, using rule-based summary: {}", e.getMessage());
            return fallback.summarize(p);
        }
    }
}
