package ru.t1.mcpulsor.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class McpulsorServerApplication {

    static void main(String[] args) {
        System.out.println("Server Application Started New Life");

        SpringApplication.run(McpulsorServerApplication.class, args);
    }
}
