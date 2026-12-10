package ru.t1.mcpulsor;

import tools.jackson.databind.json.JsonMapper;

import java.util.regex.Pattern;

public class CallToolUtil {

    private final static JsonMapper mapper = new JsonMapper();


    private static final Pattern TOOL_CALL_PATTERN =
            Pattern.compile("<tool_call>\\s*(\\{.*?})\\s*</tool_call>",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

}









