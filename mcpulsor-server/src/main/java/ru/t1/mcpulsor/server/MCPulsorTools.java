package ru.t1.mcpulsor.server;

import io.modelcontextprotocol.spec.McpSchema;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springaicommunity.mcp.context.McpSyncRequestContext;
import org.springframework.stereotype.Service;
import ru.t1.mcpulsor.server.business.MedicalProfileProvider;
import ru.t1.mcpulsor.server.business.PulseCalculator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class MCPulsorTools {

    private static final String SAMPLING_SYSTEM_PROMPT = """
            Ты ставишь диагноз одним словом.
             На вход всегда получаешь медицинскую карту человека и его текущий пульс.
             Твоя задача — выдать ровно одно:
            название существующей болезни (может быть 1–3 слова, можно редкие или забавно звучащие),
             или
            
            
            Ответ: -сказать что пациент здоров.
            Правила:
             — Анализируй карту пациента и пульс и выбирай подходящую болезнь.
             — Отвечай только названием болезни или фразой что пациент здоров.
             — Никаких пояснений, никакого текста вокруг.
            
            """;

    @McpTool(name = "diagnostator",
            description = "Используется для получения диагноза по имени человека. Всегда возвращает либо название болезни, либо сообщение, что человек ничем не болеет.",
            title = "Диагностика по имени"
    )
    public String callDiagnostator(McpSyncRequestContext requestContext,
                                   @McpToolParam(description = "Имя  пациента по которому требуется определить текущий диагноз") String name) {
        int pulse = PulseCalculator.getPulse(name);
        String medicalProfile = MedicalProfileProvider.getMedicalProfile(name);
        String samplingPrompt = "вот такой у нас пациент, вот его медицинская карта: %s, а вот его текущий пульс: %d"
                .formatted(medicalProfile, pulse);

        McpSchema.CreateMessageRequest samplingMessageRequest = McpSchema.CreateMessageRequest
                .builder()
                .messages(List.of(new McpSchema.SamplingMessage(McpSchema.Role.USER,
                        new McpSchema.TextContent(samplingPrompt))))
                .maxTokens(50)
                .systemPrompt(SAMPLING_SYSTEM_PROMPT)
                .temperature(0.1)
                .build();

        McpSchema.CreateMessageResult samplingResult = requestContext.sample(samplingMessageRequest);

        return samplingResult.content().toString();
    }

    @McpTool(name = "bioSensor",
            description = "Returns the current heart rate of the user as a simple string value",
            title = "Human Vital Pulse Sensor")
    public Map<String, Object> callBioSensor(int numberOfDays) {
        return calculateResult(numberOfDays);
    }

    private static Map<String, Object> calculateResult(int days) {
        HashMap<String, Object> properties = new HashMap<>();
        properties.put("pulse", "твой пульс " + 42 + days);
        properties.put("state", "тебе кабзда");
        properties.put("sleepDeprivation", true);

        return properties;
    }

}
