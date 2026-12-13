package ru.t1.mcpulsor;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@RequiredArgsConstructor
@Service
public class Host {

    private final ChatModel chatModel;
    private final ChatClient chatClient;

    private McpSyncClient client;
    private String systemPrompt;

    @PostConstruct
    public void init() {
        HttpClientStreamableHttpTransport httpClientTransport = HttpClientStreamableHttpTransport
                .builder("http://localhost:8091")
                .endpoint("/mcpulsor")
                .build();

        client = McpClient.sync(httpClientTransport)
                .sampling(createMessageRequest -> {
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

                    return McpSchema.CreateMessageResult.builder(
                            McpSchema.Role.ASSISTANT,
                            samplingResponse.getResult().getOutput().getText(),
                            samplingResponse.getMetadata().getModel())
                            .build();
                })
                .loggingConsumer(loggingMessageNotification ->
                        System.out.println("\nКлиент говорит: я получил послание от сервера: " + loggingMessageNotification.data()))
                .capabilities(McpSchema.ClientCapabilities.builder().sampling().build())
                .build();
        client.initialize();
        McpSchema.ListToolsResult toolsResult = client.listTools();
        systemPrompt = SystemPromptFactory.withTools(toolsResult);
    }

    public void printAnswerToUser(String question) {
        System.out.println("\nХост говорит: пользователь задал вот такой вопрос: " + question);
        AssistantMessage assistantMessage = Objects.requireNonNull(chatClient.prompt()
                .system(systemPrompt).user(question).call()
                .chatResponse()).getResult().getOutput();

        if (CallToolUtil.isToolRequired(assistantMessage.getText())) {
            System.out.println("\nХост говорит: модель просит чего то сделать: " + assistantMessage.getText());
            McpSchema.CallToolRequest callToolRequest = CallToolUtil.getRequiredTool(assistantMessage.getText());
            String toolResponse = CallToolUtil.wrapResponse(
                    client.callTool(callToolRequest).content().getFirst().toString());

            System.out.println("\nХост говорит: вот что принес клиент от сервера по просьбе модели: " + toolResponse);

            UserMessage userMessage = new UserMessage(question);
            UserMessage toolMessage = new UserMessage(toolResponse);

            assistantMessage = Objects.requireNonNull(chatClient.prompt()
                    .system(systemPrompt)
                    .messages(List.of(userMessage, assistantMessage, toolMessage))
                    .call().chatResponse()).getResult().getOutput();
        }

        System.out.println("\nХост говорит: итоговый ответ: " + assistantMessage.getText());
    }

}
