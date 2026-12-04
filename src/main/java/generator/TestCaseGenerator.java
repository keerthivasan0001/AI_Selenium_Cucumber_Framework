package generator;

import code.AIService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import model.TestCase;

import java.util.ArrayList;
import java.util.List;

public class TestCaseGenerator {

    private final AIService ai = new AIService();
    private final ObjectMapper mapper = new ObjectMapper();

    public List<TestCase> generate(String requirement)
            throws Exception {

        String prompt = """
                You are a Senior QA Automation Engineer.

                Generate login test cases based on the requirement.

                Include positive, negative, boundary, UI and
                security scenarios where relevant.

                Do not invent unspecified business rules.
                Mark assumptions clearly.

                Return valid JSON in this structure:

                {
                  "testCases": [
                    {
                      "testCaseId": "TC001",
                      "title": "Login with valid credentials",
                      "testType": "Positive",
                      "preconditions": "Registered user exists",
                      "testSteps": [
                        "Open login page",
                        "Enter valid username",
                        "Enter valid password",
                        "Click Login"
                      ],
                      "testData": "Valid username and password",
                      "expectedResult": "Dashboard is displayed",
                      "priority": "High",
                      "requirementId": "REQ001"
                    }
                  ]
                }

                Requirement:
                """ + requirement;

        String response = ai.generateResponse(prompt);

        JsonNode root = mapper.readTree(response);

        JsonNode array = root.path("testCases");

        if (!array.isArray() || array.isEmpty()) {
            throw new RuntimeException(
                    "AI did not generate any test cases"
            );
        }

        List<TestCase> cases = new ArrayList<>();

        for (JsonNode node : array) {

            TestCase tc = mapper.treeToValue(
                    node,
                    TestCase.class
            );

            if (tc.testCaseId == null ||
                    tc.title == null ||
                    tc.testSteps == null ||
                    tc.expectedResult == null) {

                throw new RuntimeException(
                        "Incomplete test case returned by AI"
                );
            }

            cases.add(tc);
        }

        return cases;
    }
}