package ai.analyzer;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;

public class AIExecutionAnalyzer {

    private static final ObjectMapper mapper =
            new ObjectMapper();

    private static final String OLLAMA_URL =
            "http://localhost:11434/api/chat";

    private static final String MODEL =
            "llama3.1";

    private static final String DEFAULT_JSON =
            "target/cucumber-report.json";

    private static final String DEFAULT_EXCEL =
            "target/ai-analysis/AI_Execution_Analysis.xlsx";

    private static final HttpClient httpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(20))
                    .build();

    record Failure(
            String testCaseId,
            String feature,
            String scenario,
            String step,
            String errorMessage,
            String stackTrace,
            String tags
    ) {}

    record ScenarioResult(
            String testCaseId,
            String feature,
            String scenario,
            String status
    ) {}

    record AIAnalysis(
            String category,
            String rootCause,
            String suggestedFix,
            String stepsToFix,
            String retestingSteps,
            String priority,
            String confidence,
            String missingEvidence
    ) {}

    public static void main(String[] args) {

        String jsonPath = args.length > 0
                ? args[0] : DEFAULT_JSON;

        String excelPath = args.length > 1
                ? args[1] : DEFAULT_EXCEL;

        String model = args.length > 2
                ? args[2] : MODEL;

        try {

            System.out.println(
                    "Starting AI Execution Analyzer..."
            );

            JsonNode root = mapper.readTree(
                    Files.readString(Path.of(jsonPath))
            );

            List<ScenarioResult> scenarios =
                    new ArrayList<>();

            List<Failure> failures =
                    extractResults(root, scenarios);

            System.out.println(
                    "Total Scenarios: " + scenarios.size()
            );

            long passed = scenarios.stream()
                    .filter(s -> s.status().equals("PASSED"))
                    .count();

            long failed = scenarios.stream()
                    .filter(s -> s.status().equals("FAILED"))
                    .count();

            long other = scenarios.size() - passed - failed;

            System.out.println("Passed: " + passed);
            System.out.println("Failed: " + failed);
            System.out.println("Other: " + other);

            List<AIAnalysis> analyses =
                    new ArrayList<>();

            for (Failure failure : failures) {

                System.out.println(
                        "\nAnalyzing: " + failure.scenario()
                );

                AIAnalysis analysis =
                        analyzeWithOllama(failure, model);

                analyses.add(analysis);
            }

            generateExcel(
                    scenarios,
                    failures,
                    analyses,
                    excelPath
            );

            System.out.println(
                    "\nExcel report generated successfully!"
            );

            System.out.println(
                    "Location: " + excelPath
            );

        } catch (Exception e) {

            System.err.println(
                    "Analyzer execution failed: "
                            + e.getMessage()
            );

            e.printStackTrace();
        }
    }

    // ----------------------------------------
    // STEP 1: READ CUCUMBER JSON
    // ----------------------------------------

    private static List<Failure> extractResults(
            JsonNode root,
            List<ScenarioResult> scenarios) {

        List<Failure> failures = new ArrayList<>();

        if (!root.isArray()) {
            throw new IllegalArgumentException(
                    "Unsupported Cucumber JSON format. "
                            + "Expected a root JSON array."
            );
        }

        for (JsonNode featureNode : root) {

            String featureName =
                    featureNode.path("name").asText("Unknown Feature");

            JsonNode elements =
                    featureNode.path("elements");

            for (JsonNode element : elements) {

                // Ignore Background elements
                if (!"scenario".equals(
                        element.path("type").asText())) {
                    continue;
                }

                String scenarioName =
                        element.path("name").asText();

                String tags = getTags(element);

                String testCaseId =
                        getTestCaseId(element);

                boolean hasFailure = false;
                boolean hasOtherStatus = false;

                for (JsonNode step : element.path("steps")) {

                    JsonNode result =
                            step.path("result");

                    String status =
                            result.path("status").asText("unknown");

                    if ("failed".equalsIgnoreCase(status)) {

                        hasFailure = true;

                        String errorMessage =
                                result.path("error_message")
                                        .asText("No error message");

                        failures.add(
                                new Failure(
                                        testCaseId,
                                        featureName,
                                        scenarioName,
                                        step.path("name").asText(),
                                        errorMessage,
                                        errorMessage,
                                        tags
                                )
                        );

                    } else if (!"passed".equalsIgnoreCase(status)) {

                        hasOtherStatus = true;
                    }
                }

                String finalStatus;

                if (hasFailure) {
                    finalStatus = "FAILED";
                } else if (hasOtherStatus) {
                    finalStatus = "OTHER";
                } else {
                    finalStatus = "PASSED";
                }

                scenarios.add(
                        new ScenarioResult(
                                testCaseId,
                                featureName,
                                scenarioName,
                                finalStatus
                        )
                );
            }
        }

        return failures;
    }

    private static String getTags(JsonNode element) {

        List<String> tags = new ArrayList<>();

        for (JsonNode tag : element.path("tags")) {
            tags.add(tag.path("name").asText());
        }

        return String.join(", ", tags);
    }

    private static String getTestCaseId(JsonNode element) {

        for (JsonNode tag : element.path("tags")) {

            String name = tag.path("name").asText();

            if (name.matches("@TC\\d+")) {
                return name.substring(1);
            }
        }

        return "N/A";
    }

    // ----------------------------------------
    // STEP 2: OLLAMA AI ANALYSIS
    // ----------------------------------------

    private static AIAnalysis analyzeWithOllama(
            Failure failure,
            String model) {

        try {

            String prompt = """
                    You are a senior QA Automation Engineer.

                    Analyze this Cucumber Selenium test failure.

                    Test Case ID: %s
                    Feature: %s
                    Scenario: %s
                    Failed Step: %s
                    Error Message: %s
                    Stack Trace: %s

                    Identify the most likely failure category.

                    Allowed categories:
                    Application Bug,
                    Locator Issue,
                    Synchronization Issue,
                    Test Data Issue,
                    Environment Issue,
                    Assertion Failure,
                    Automation Script Issue,
                    Unknown.

                    Return ONLY valid JSON with these fields:

                    {
                      "category": "",
                      "rootCause": "",
                      "suggestedFix": "",
                      "stepsToFix": "",
                      "retestingSteps": "",
                      "priority": "",
                      "confidence": "",
                      "missingEvidence": ""
                    }

                    Important:
                    - Treat your classification as a hypothesis.
                    - Do not claim a confirmed application defect
                      without sufficient evidence.
                    - If evidence is insufficient, explain what is missing.
                    - Do not invent application behavior.
                    """.formatted(
                    failure.testCaseId(),
                    failure.feature(),
                    failure.scenario(),
                    failure.step(),
                    failure.errorMessage(),
                    failure.stackTrace()
            );

            ObjectNode payload =
                    mapper.createObjectNode();

            payload.put("model", model);
            payload.put("stream", false);
            payload.put("format", "json");

            ObjectNode message =
                    mapper.createObjectNode();

            message.put("role", "user");
            message.put("content", prompt);

            payload.putArray("messages").add(message);

            HttpRequest request =
                    HttpRequest.newBuilder()
                            .uri(URI.create(OLLAMA_URL))
                            .timeout(Duration.ofSeconds(300))
                            .header(
                                    "Content-Type",
                                    "application/json"
                            )
                            .POST(
                                    HttpRequest.BodyPublishers.ofString(
                                            mapper.writeValueAsString(payload)
                                    )
                            )
                            .build();

            HttpResponse<String> response =
                    httpClient.send(
                            request,
                            HttpResponse.BodyHandlers.ofString()
                    );

            if (response.statusCode() != 200) {
                throw new RuntimeException(
                        "Ollama HTTP status: "
                                + response.statusCode()
                );
            }

            JsonNode responseNode =
                    mapper.readTree(response.body());

            String content =
                    responseNode.path("message")
                            .path("content")
                            .asText();

            JsonNode aiJson =
                    mapper.readTree(content);

            return new AIAnalysis(
                    getField(aiJson, "category"),
                    getField(aiJson, "rootCause"),
                    getField(aiJson, "suggestedFix"),
                    getField(aiJson, "stepsToFix"),
                    getField(aiJson, "retestingSteps"),
                    getField(aiJson, "priority"),
                    getField(aiJson, "confidence"),
                    getField(aiJson, "missingEvidence")
            );

        } catch (Exception e) {

            System.err.println(
                    "Ollama analysis failed: " + e.getMessage()
            );

            return new AIAnalysis(
                    "Unknown",
                    "AI analysis unavailable",
                    "Check Ollama service and model configuration",
                    "1. Start Ollama. 2. Verify the model. "
                            + "3. Retry analysis.",
                    "Rerun the failed test after investigation.",
                    "Unknown",
                    "0%",
                    "AI analysis could not be completed"
            );
        }
    }

    private static String getField(
            JsonNode node,
            String field) {

        return node.path(field).asText("Not provided");
    }

    // ----------------------------------------
    // STEP 3: GENERATE EXCEL REPORT
    // ----------------------------------------

    private static void generateExcel(
            List<ScenarioResult> scenarios,
            List<Failure> failures,
            List<AIAnalysis> analyses,
            String excelPath) throws Exception {

        Path output = Path.of(excelPath);

        if (output.getParent() != null) {
            Files.createDirectories(output.getParent());
        }

        try (Workbook workbook = new XSSFWorkbook()) {

            createSummarySheet(workbook, scenarios);

            createFailureSheet(
                    workbook,
                    failures,
                    analyses
            );

            try (OutputStream out =
                         Files.newOutputStream(output)) {

                workbook.write(out);
            }
        }
    }

    private static void createSummarySheet(
            Workbook workbook,
            List<ScenarioResult> scenarios) {

        Sheet sheet =
                workbook.createSheet("Execution Summary");

        String[] headers = {
                "Test Case ID",
                "Feature",
                "Scenario",
                "Status"
        };

        Row header = sheet.createRow(0);

        for (int i = 0; i < headers.length; i++) {
            header.createCell(i).setCellValue(headers[i]);
        }

        int rowNum = 1;

        for (ScenarioResult scenario : scenarios) {

            Row row = sheet.createRow(rowNum++);

            row.createCell(0)
                    .setCellValue(scenario.testCaseId());

            row.createCell(1)
                    .setCellValue(scenario.feature());

            row.createCell(2)
                    .setCellValue(scenario.scenario());

            row.createCell(3)
                    .setCellValue(scenario.status());
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private static void createFailureSheet(
            Workbook workbook,
            List<Failure> failures,
            List<AIAnalysis> analyses) {

        Sheet sheet =
                workbook.createSheet("Failure Analysis");

        String[] headers = {
                "Test Case ID",
                "Feature",
                "Scenario",
                "Failed Step",
                "Failure Error Message",
                "Failure Category",
                "Root Cause Analysis",
                "Suggested Fix",
                "Step-by-Step Fix",
                "Retesting Steps",
                "Priority",
                "AI Confidence",
                "Missing Evidence",
                "QA Comments",
                "Final Defect Status"
        };

        Row header = sheet.createRow(0);

        for (int i = 0; i < headers.length; i++) {
            header.createCell(i).setCellValue(headers[i]);
        }

        for (int i = 0; i < failures.size(); i++) {

            Failure failure = failures.get(i);
            AIAnalysis ai = analyses.get(i);

            Row row = sheet.createRow(i + 1);

            row.createCell(0).setCellValue(failure.testCaseId());
            row.createCell(1).setCellValue(failure.feature());
            row.createCell(2).setCellValue(failure.scenario());
            row.createCell(3).setCellValue(failure.step());
            row.createCell(4).setCellValue(failure.errorMessage());
            row.createCell(5).setCellValue(ai.category());
            row.createCell(6).setCellValue(ai.rootCause());
            row.createCell(7).setCellValue(ai.suggestedFix());
            row.createCell(8).setCellValue(ai.stepsToFix());
            row.createCell(9).setCellValue(ai.retestingSteps());
            row.createCell(10).setCellValue(ai.priority());
            row.createCell(11).setCellValue(ai.confidence());
            row.createCell(12).setCellValue(ai.missingEvidence());
            row.createCell(13).setCellValue("");
            row.createCell(14).setCellValue("Pending QA Review");
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}

