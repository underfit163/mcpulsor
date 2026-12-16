package ru.t1.mcpulsor;

import io.modelcontextprotocol.spec.McpSchema;
import lombok.RequiredArgsConstructor;
import org.springaicommunity.mcp.annotation.McpLogging;
import org.springaicommunity.mcp.annotation.McpSampling;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.stereotype.Service;

import java.util.Objects;

@RequiredArgsConstructor
@Service
public class Host {

    private final ChatModel chatModel;
    private final ChatClient chatClient;

    @McpLogging(clients = "mcpulsor-server")
    public void logClient(McpSchema.LoggingMessageNotification loggingMessageNotification) {
        System.out.println("\nКлиент говорит: я получил послание от сервера: " + loggingMessageNotification.data());
    }

    @McpSampling(clients = "mcpulsor-server")
    public McpSchema.CreateMessageResult sampling(McpSchema.CreateMessageRequest createMessageRequest) {
        ChatClient samplingChatClient = ChatClient.builder(chatModel)
                .defaultOptions(OllamaChatOptions.builder()
                        .numPredict(createMessageRequest.maxTokens())
                        .temperature(createMessageRequest.temperature())
                        .build())
                .build();

        ChatResponse samplingResponse = Objects.requireNonNull(samplingChatClient.prompt()
                .system(createMessageRequest.systemPrompt())
                .user(createMessageRequest.messages().getFirst().content().toString())
                .call()
                .chatResponse());

        return McpSchema.CreateMessageResult.builder()
                .role(McpSchema.Role.ASSISTANT)
                .message(samplingResponse.getResult().getOutput().getText())
                .model(samplingResponse.getMetadata().getModel())
                .build();
    }

    public void printAnswerToUser(String question) {
        System.out.println("\nХост говорит: пользователь задал вот такой вопрос: " + question);
        AssistantMessage assistantMessage = Objects.requireNonNull(chatClient.prompt()
                .system("Отвечай на русском")
                .user(question).call()
                .chatResponse()).getResult().getOutput();

        System.out.println(assistantMessage.getText());
    }

}
