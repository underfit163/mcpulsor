package ru.t1.mcpulsor;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class McpulsorHostApplication {



    @Bean
    public ChatClient chatClient(ChatModel chatModel,ToolCallbackProvider toolCallbackProvider) {
        return ChatClient.builder(chatModel)
                .defaultToolCallbacks(toolCallbackProvider)
                .defaultOptions(OllamaChatOptions.builder()
                        .temperature(0.1)
                        .topK(10)
                        .topP(0.95)
                        .repeatPenalty(1.0)
                        .build())
                .build();
    }

    public static void main(String[] args) {
        String firstQuestion = "какой у меня пульс?";
        String secondQuestion = "как дела?";
        String thirdQuestion = "какой у меня будет пульс если к нему прибавить 1000?";
        SpringApplication.run(McpulsorHostApplication.class, args);

    }

}
