import reader.RequirementReader;
import generator.TestCaseGenerator;
import exporter.JsonExporter;
import exporter.ExcelExporter;
import model.TestCase;

import java.util.List;

public class Main {

    public static void main(String[] args) {

        try {

            // Step 1: Read login requirement
            RequirementReader reader =
                    new RequirementReader();

            String requirement = reader.readFile(
                    "src/main/resources/Login_Requirement.txt"
            );

            System.out.println("Requirement loaded.");

            // Step 2: Generate test cases using AI
            TestCaseGenerator generator =
                    new TestCaseGenerator();

            List<TestCase> cases =
                    generator.generate(requirement);

            System.out.println(
                    "Generated test cases: " + cases.size()
            );

            // Step 3: Export JSON
            JsonExporter json = new JsonExporter();

            json.export(cases);

            // Step 4: Export Excel
            ExcelExporter excel = new ExcelExporter();

            excel.export(cases);

            System.out.println(
                    "AI login test case generation completed!"
            );

        } catch (Exception e) {

            System.err.println(
                    "Error: " + e.getMessage()
            );

           // e.printStackTrace();
        }
    }
}