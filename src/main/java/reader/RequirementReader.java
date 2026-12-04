package reader;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;

import java.nio.file.*;
import java.io.*;

public class RequirementReader {

    public String readFile(String filePath) throws Exception {

        Path path = Path.of(filePath);

        if (!Files.exists(path)) {
            throw new FileNotFoundException(filePath);
        }

        String extension = path.toString()
                .substring(path.toString().lastIndexOf(".") + 1)
                .toLowerCase();

        String content;

        switch (extension) {

            case "txt":
                content = Files.readString(path);
                break;

            case "pdf":
                try (PDDocument pdf =
                             Loader.loadPDF(path.toFile())) {
                    content = new PDFTextStripper().getText(pdf);
                }
                break;

            case "docx":
                try (InputStream input =
                             Files.newInputStream(path);
                     XWPFDocument doc = new XWPFDocument(input)) {

                    StringBuilder text = new StringBuilder();

                    doc.getParagraphs().forEach(p ->
                            text.append(p.getText()).append("\n"));

                    doc.getTables().forEach(table ->
                            table.getRows().forEach(row ->
                                    row.getTableCells().forEach(cell ->
                                            text.append(cell.getText())
                                                    .append("\n"))));

                    content = text.toString();
                }
                break;

            default:
                throw new IllegalArgumentException(
                        "Only TXT, PDF and DOCX files are supported"
                );
        }

        if (content.isBlank()) {
            throw new IllegalArgumentException(
                    "Requirement document is empty"
            );
        }

        return content;
    }
}