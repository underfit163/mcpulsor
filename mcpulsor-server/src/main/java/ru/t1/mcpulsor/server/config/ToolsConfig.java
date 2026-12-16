package ru.t1.mcpulsor.server.config;

import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.t1.mcpulsor.server.Allergator;

import java.util.List;

@Configuration
public class ToolsConfig {

    @Bean
    public List<ToolCallback> toolCallbacks() {
        return List.of(ToolCallbacks.from(new Allergator()));
    }

}
