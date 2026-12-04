package exporter;

import model.TestCase;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.*;
import java.nio.file.*;
import java.util.List;

public class ExcelExporter {

    public void export(List<TestCase> cases)
            throws Exception {

        Files.createDirectories(Path.of("output"));

        try (Workbook workbook = new XSSFWorkbook()) {

            Sheet sheet = workbook.createSheet("Login Test Cases");

            String[] headers = {
                    "Test Case ID",
                    "Title",
                    "Type",
                    "Preconditions",
                    "Steps",
                    "Test Data",
                    "Expected Result",
                    "Priority",
                    "Requirement ID"
            };

            Row header = sheet.createRow(0);

            for (int i = 0; i < headers.length; i++) {
                header.createCell(i).setCellValue(headers[i]);
            }

            int rowNum = 1;

            for (TestCase tc : cases) {

                Row row = sheet.createRow(rowNum++);

                row.createCell(0).setCellValue(tc.testCaseId);
                row.createCell(1).setCellValue(tc.title);
                row.createCell(2).setCellValue(tc.testType);
                row.createCell(3).setCellValue(tc.preconditions);

                row.createCell(4).setCellValue(
                        String.join("\n", tc.testSteps));

                row.createCell(5).setCellValue(tc.testData);
                row.createCell(6).setCellValue(tc.expectedResult);
                row.createCell(7).setCellValue(tc.priority);
                row.createCell(8).setCellValue(tc.requirementId);
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.setColumnWidth(i, 6000);
            }

            sheet.createFreezePane(0, 1);

            try (FileOutputStream out =
                         new FileOutputStream(
                                 "output/testcases.xlsx")) {

                workbook.write(out);
            }
        }

        System.out.println("Excel file generated successfully.");
    }
}