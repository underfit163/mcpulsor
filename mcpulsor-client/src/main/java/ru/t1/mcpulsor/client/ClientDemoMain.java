package ru.t1.mcpulsor.client;


import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.client.transport.ServerParameters;
import io.modelcontextprotocol.client.transport.StdioClientTransport;
import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.spec.McpSchema;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

public class ClientDemoMain {

    static void main() {
        useHttpClientTransportProvider();

        //useStdioClientTransportProvider();
    }

    private static void useHttpClientTransportProvider() {
        HttpClientStreamableHttpTransport clientTransport = HttpClientStreamableHttpTransport
                .builder("http://localhost:8091/mcpulsor")
                .endpoint("/mcpulsor")
                .build();

/*        try (McpSyncClient client = McpClient.sync(clientTransport).build()) {
            client.initialize();
            client.listTools().tools().forEach(System.out::println);
            client.callTool(McpSchema.CallToolRequest
                    .builder("bioSensor")
                    .arguments(Map.of("days", 777))
                    .build()).content().forEach(System.out::println);
        }*/

        try (McpSyncClient client = McpClient.sync(clientTransport).build()) {
            client.initialize();
            client.listTools().tools().forEach(System.out::println);
            client.callTool(McpSchema.CallToolRequest
                    .builder("diagnostator")
                    .arguments(Map.of("name", "Коля"))
                    .build()).content().forEach(System.out::println);
        }
    }

    private static void useStdioClientTransportProvider() {
        ServerParameters serverParameters = ServerParameters.builder("java").arg("-jar /app/app.jar").build();
        StdioClientTransport stdioClientTransport = new StdioClientTransport(serverParameters, new JacksonMcpJsonMapper(new JsonMapper()));

        try (McpSyncClient client = McpClient.sync(stdioClientTransport).build()) {
            client.initialize();
            client.listTools().tools().forEach(System.out::println);
            client.callTool(McpSchema.CallToolRequest
                    .builder("bioSensor")
                    .arguments(Map.of("days", 777))
                    .build()).content().forEach(System.out::println);
        }
    }
}
