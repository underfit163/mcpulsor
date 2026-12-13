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
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

public class McpulsorServerApplication {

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
                        createBioSensorSchema()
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

        McpSchema.Tool bioSensorTool = McpSchema.Tool.builder(
                        "bioSensor",
                        new JacksonMcpJsonMapper(new JsonMapper()),
                        createBioSensorSchema()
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

        McpServer.sync(transportProvider)
                .serverInfo("mcpulsor", "1.0.0-RELEASE") // рассказываем про сервер
                .capabilities(createServerCapabilities())
                .tools(bioSensorToolSpec)
                .build();

        Server server = new Server(8091);

        ServletContextHandler contextHandler = new ServletContextHandler(ServletContextHandler.SESSIONS);
        contextHandler.setContextPath("/");
        contextHandler.addServlet(new ServletHolder(transportProvider), "/*");

        server.setHandler(contextHandler);

        server.start();
        server.join();
    }

    private static String createBioSensorSchema() {
        ObjectNode root = new JsonMapper().createObjectNode().put("type", "object");
        root.putObject("properties")
                .putObject("days")
                .put("type", "integer")
                .put("description", "Number of past days to include in the pulse reading request");
        root.putArray("required").add("days");
        return root.toString();
    }

    private static McpSchema.ServerCapabilities createServerCapabilities() {

        return McpSchema.ServerCapabilities.builder().tools(true).build();
    }
}
