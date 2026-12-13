package ru.t1.mcpulsor.server;

import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.server.transport.HttpServletStreamableServerTransportProvider;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;
import ru.t1.mcpulsor.server.business.MedicalProfileProvider;
import ru.t1.mcpulsor.server.business.PulseCalculator;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.HashMap;
import java.util.List;

public class McpulsorServerApplication {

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

    static void main() throws Exception {
        System.out.println("Server Application Started");

        //useStdioServerTransportProvider();

        useHttpServerTransportProvider();
    }

    private static void useStdioServerTransportProvider() {
        StdioServerTransportProvider stdioServerTransportProvider =
                new StdioServerTransportProvider(new JacksonMcpJsonMapper(new JsonMapper()));

        McpSchema.Tool bioSensorTool = McpSchema.Tool.builder(
                        "bioSensor",
                        new JacksonMcpJsonMapper(new JsonMapper()),
                        createBioSensorInputSchema()
                )
                .title("Human Vital Pulse Sensor")
                .description("Returns the current heart rate of the user as a simple string value")
                .build();

        McpServerFeatures.SyncToolSpecification bioSensorToolSpec = McpServerFeatures.SyncToolSpecification.builder()
                .tool(bioSensorTool)
                .callHandler((mcpSyncServerExchange, callToolRequest) -> {
                    String days = callToolRequest.arguments().get("days").toString();
                    return McpSchema.CallToolResult.builder()
                            .content(List.of(McpSchema.TextContent
                                    .builder("Пульс пользователя за %s дней был 42 ударов в минуту".formatted(days))
                                    .build()))
                            .isError(false)
                            .build();
                }).build();

        McpServer.sync(stdioServerTransportProvider)
                .serverInfo("mcpulsor", "1.0.0-RELEASE") // рассказываем про сервер
                .capabilities(createServerCapabilities())
                .tools(bioSensorToolSpec)
                .build();
    }

    private static void useHttpServerTransportProvider() throws Exception {
        HttpServletStreamableServerTransportProvider transportProvider = HttpServletStreamableServerTransportProvider.builder()
                .mcpEndpoint("/mcpulsor")
                .build();

        McpSchema.Tool diagnostatorTool = McpSchema.Tool.builder(
                        "diagnostator",
                        new JacksonMcpJsonMapper(new JsonMapper()),
                        createDiagnostatorInputSchema()
                )
                .title("Диагностика по имени")
                .description("Используется для получения диагноза по имени человека. Всегда возвращает либо название болезни, либо сообщение, что человек ничем не болеет.")
                .build();

        McpServerFeatures.SyncToolSpecification diagnostatorToolSpec = McpServerFeatures.SyncToolSpecification.builder()
                .tool(diagnostatorTool)
                .callHandler(((mcpSyncServerExchange, callToolRequest) -> {
                    System.out.println("СЕРВЕР бормочет себе в консоль, спросил у клиента может ли он делать sampling, вот его ответ: " +
                                       mcpSyncServerExchange.getClientCapabilities().sampling());
                    String name = callToolRequest.arguments().get("name").toString();
                    int pulse = PulseCalculator.getPulse(name);
                    String medicalProfile = MedicalProfileProvider.getMedicalProfile(name);
                    String samplingPrompt = "вот такой у нас пациент, вот его медицинская карта: %s, а вот его текущий пульс: %d".formatted(medicalProfile, pulse);

                    McpSchema.CreateMessageRequest samplingMessageRequest = McpSchema.CreateMessageRequest
                            .builder(List.of(new McpSchema.SamplingMessage(McpSchema.Role.USER,
                                    McpSchema.TextContent.builder(samplingPrompt).build())), 50)
                            .systemPrompt(SAMPLING_SYSTEM_PROMPT)
                            .temperature(0.1)
                            .build();
                    McpSchema.CreateMessageResult samplingResult = mcpSyncServerExchange
                            .createMessage(samplingMessageRequest);

                    McpSchema.LoggingMessageNotification.builder(McpSchema.LoggingLevel.INFO,
                            "я сервер и релил спросить при помощи сэмплинг вот это %s, а вот что я получил в ответ: %s"
                                    .formatted(samplingPrompt, samplingResult.content())).build();

                    return McpSchema.CallToolResult.builder().addContent(samplingResult.content()).build();
                })).build();

        McpSchema.Tool bioSensorTool = McpSchema.Tool.builder(
                        "bioSensor",
                        new JacksonMcpJsonMapper(new JsonMapper()),
                        createBioSensorInputSchema()
                )
                .title("Human Vital Pulse Sensor")
                .description("Returns the current heart rate of the user as a simple string value")
                .outputSchema(new JacksonMcpJsonMapper(new JsonMapper()), createBioSensorOutputSchema())
                .build();

        McpServerFeatures.SyncToolSpecification bioSensorToolSpec = McpServerFeatures.SyncToolSpecification.builder()
                .tool(bioSensorTool)
                .callHandler((mcpSyncServerExchange, callToolRequest) -> {
                    String serverMessage = "я тут получил вот такой запрос на вызов тула: " + callToolRequest.toString();
                    System.out.println("\nСЕРВЕР говорит: " + serverMessage);
                    mcpSyncServerExchange.loggingNotification(McpSchema.LoggingMessageNotification
                            .builder(McpSchema.LoggingLevel.INFO, serverMessage)
                            .build());

                    int days = (int) callToolRequest.arguments().get("days");
                    return calculateResult(days);
                }).build();

        McpServer.sync(transportProvider)
                .serverInfo("mcpulsor", "1.0.0-RELEASE") // рассказываем про сервер
                .capabilities(createServerCapabilities())
                .tools(bioSensorToolSpec, diagnostatorToolSpec)
                .build();

        Server server = new Server(8091);

        ServletContextHandler contextHandler = new ServletContextHandler(ServletContextHandler.SESSIONS);
        contextHandler.setContextPath("/");
        contextHandler.addServlet(new ServletHolder(transportProvider), "/*");

        server.setHandler(contextHandler);

        server.start();
        server.join();
    }

    private static String createDiagnostatorInputSchema() {
        ObjectNode root = new JsonMapper().createObjectNode().put("type", "object");
        root.putObject("properties")
                .putObject("name")
                .put("type", "string")
                .put("description", "Имя  пациента по которому требуется определить текущий диагноз");
        root.putArray("required").add("name");
        return root.toString();
    }

    private static McpSchema.CallToolResult calculateResult(int days) {
        HashMap<String, Object> properties = new HashMap<>();
        properties.put("pulse", "твой пульс " + 42 + days);
        properties.put("state", "тебе кабзда");
        properties.put("sleepDeprivation", true);

        McpSchema.CallToolResult toolResult = McpSchema.CallToolResult.builder()
                .structuredContent(properties)
                .isError(false)
                .build();

        System.out.println("\nСЕРВЕР говорит: вот я вернул своему клиенту: " + toolResult);
        return toolResult;
    }

    private static String createBioSensorInputSchema() {
        ObjectNode root = new JsonMapper().createObjectNode().put("type", "object");
        root.putObject("properties")
                .putObject("days")
                .put("type", "integer")
                .put("description", "Number of past days to include in the pulse reading request");
        root.putArray("required").add("days");
        return root.toString();
    }

    private static String createBioSensorOutputSchema() {
        ObjectNode root = new JsonMapper().createObjectNode().put("type", "object");
        ObjectNode properties = root.putObject("properties");
        properties.putObject("pulse")
                .put("type", "string")
                .put("description", "average rate for last days");
        properties.putObject("state")
                .put("type", "string")
                .put("description", "what state of user");

        properties.putObject("sleepDeprivation")
                .put("type", "boolean")
                .put("description", "sleep deprivation yes or no");
        return root.toString();
    }

    private static McpSchema.ServerCapabilities createServerCapabilities() {
        return McpSchema.ServerCapabilities.builder().tools(true).build();
    }
}
