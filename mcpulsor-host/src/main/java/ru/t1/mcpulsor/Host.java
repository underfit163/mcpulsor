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
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@RequiredArgsConstructor
@Service
public class Host {

    private final ChatClient chatClient;

    private McpSyncClient client;
    private String systemPrompt;

    @PostConstruct
    public void init() {
        HttpClientStreamableHttpTransport httpClientTransport = HttpClientStreamableHttpTransport
                .builder("http://localhost:8091")
                .endpoint("/mcpulsor")
                .build();

        client = McpClient.sync(httpClientTransport).build();
        client.initialize();
        McpSchema.ListToolsResult toolsResult = client.listTools();
        systemPrompt = SystemPromptFactory.withTools(toolsResult);
    }

    public void printAnswerToUser(String question) {
        AssistantMessage assistantMessage = Objects.requireNonNull(chatClient.prompt()
                .system(systemPrompt).user(question).call()
                .chatResponse()).getResult().getOutput();

        System.out.println("assistantMessage:\n" + assistantMessage.getText());

        if (CallToolUtil.isToolRequired(assistantMessage.getText())) {
            McpSchema.CallToolRequest callToolRequest = CallToolUtil.getRequiredTool(assistantMessage.getText());
            String toolResponse = CallToolUtil.wrapResponse(
                    client.callTool(callToolRequest).content().getFirst().toString());

            System.out.println("toolResponse:\n" + toolResponse);

            UserMessage userMessage = new UserMessage(question);
            UserMessage toolMessage = new UserMessage(toolResponse);

            assistantMessage = Objects.requireNonNull(chatClient.prompt()
                    .system(systemPrompt)
                    .messages(List.of(userMessage, assistantMessage, toolMessage))
                    .call().chatResponse()).getResult().getOutput();
        }

        System.out.println("Result assistantMessage:\n" + assistantMessage.getText());
    }

}
