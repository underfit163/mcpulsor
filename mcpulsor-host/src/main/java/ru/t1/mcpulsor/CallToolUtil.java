package ru.t1.mcpulsor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import io.modelcontextprotocol.spec.McpSchema;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CallToolUtil {

    private final static JsonMapper mapper = new JsonMapper();

    private static final Pattern TOOL_CALL_PATTERN =
            Pattern.compile("<tool_call>\\s*(\\{.*?})\\s*</tool_call>",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    public static boolean isToolRequired(String modelAnswer) {
        return TOOL_CALL_PATTERN.matcher(modelAnswer).find();
    }

    public static McpSchema.CallToolRequest getRequiredTool(String modelAnswer) {
        Matcher matcher = TOOL_CALL_PATTERN.matcher(modelAnswer);
        if (!matcher.find()) {
            throw new IllegalArgumentException("Expected a <tool_call> block in the model response");
        }

        String toolCallRequestJson = matcher.group(1).trim();
        JsonNode tool;
        try {
            tool = mapper.readTree(toolCallRequestJson);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Invalid JSON in <tool_call>", e);
        }
        String toolName = tool.path("name").asText();
        JsonNode parameters = tool.path("parameters");

        Map<String, Object> arguments = mapper.convertValue(parameters, new TypeReference<>() {});
        return McpSchema.CallToolRequest.builder()
                .name(toolName)
                .arguments(arguments)
                .build();
    }

    public static String wrapResponse(String toolResult) {
        return String.format(
                "<tool_response>%n%s%n</tool_response>",
                toolResult
        );
    }

}
