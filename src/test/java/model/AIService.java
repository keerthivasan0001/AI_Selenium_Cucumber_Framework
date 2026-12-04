package model;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;

public class AIService {

    private final ObjectMapper mapper = new ObjectMapper();

    public String generateResponse(String prompt) throws Exception {

        String model = System.getenv()
                .getOrDefault("OLLAMA_MODEL", "llama3.1:8b");

        String url = System.getenv()
                .getOrDefault(
                        "OLLAMA_BASE_URL",
                        "http://localhost:11434"
                );

        ObjectNode body = mapper.createObjectNode();

        body.put("model", model);
        body.put("stream", false);
        body.put("format", "json");

        body.putArray("messages")
                .addObject()
                .put("role", "user")
                .put("content", prompt);

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(20))
                .build();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url + "/api/chat"))
                .timeout(Duration.ofMinutes(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        mapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = client.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        if (response.statusCode() != 200) {
            throw new RuntimeException(response.body());
        }

        JsonNode root = mapper.readTree(response.body());

        return root.path("message")
                .path("content")
                .asText();
    }
}