package exporter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import model.TestCase;

import java.nio.file.*;
import java.util.*;

public class JsonExporter {

    public void export(List<TestCase> cases)
            throws Exception {

        ObjectMapper mapper = new ObjectMapper();

        mapper.enable(
                SerializationFeature.INDENT_OUTPUT
        );

        Files.createDirectories(Path.of("output"));

        Map<String, Object> result =
                Map.of("testCases", cases);

        mapper.writeValue(
                Path.of("output/testcases.json").toFile(),
                result
        );

        System.out.println("JSON file generated successfully.");
    }
}