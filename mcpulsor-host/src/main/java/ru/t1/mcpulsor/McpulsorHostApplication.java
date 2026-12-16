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

    static void main(String[] args) {
        String firstQuestion = "какой у меня пульс за сегодня? я буду жить?";
        String secondQuestion = "как я себя чувствую?";
        String thirdQuestion = "учитывая мое здоровье за последние 5 дней бежать ли мне марафон?";
        String fourQuestion = "Я Коля, чем я болен?";
        Host host = SpringApplication.run(McpulsorHostApplication.class, args).getBean(Host.class);
        //host.printAnswerToUser(firstQuestion);
        //host.printAnswerToUser("как дела?");
        //host.printAnswerToUser(secondQuestion);
        //host.printAnswerToUser(thirdQuestion);
        host.printAnswerToUser(fourQuestion);
    }

}
