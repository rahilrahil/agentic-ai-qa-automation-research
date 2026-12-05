package com.raheel.agenticqa.applications.juiceshop.data;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Appends non-secret account audit rows to the project's existing test-user workbook. */
public final class TestUserExcelStore {
    private static final String SHEET = "Test Users";
    private static final String[] HEADERS = {"Application", "Username / Email", "Password", "Security question",
            "Security answer", "Purpose", "Created at", "Status", "Notes"};

    public void appendCreatedUser(Path workbookPath, JuiceShopCheckoutData data) {
        try {
            if (workbookPath.getParent() != null) Files.createDirectories(workbookPath.getParent());
            Workbook workbook = Files.isRegularFile(workbookPath) ? load(workbookPath) : new XSSFWorkbook();
            try (workbook) {
                Sheet sheet = workbook.getSheet(SHEET);
                if (sheet == null) sheet = workbook.createSheet(SHEET);
                ensureHeaders(sheet);
                int rowIndex = sheet.getLastRowNum() + 1;
                Row row = sheet.createRow(rowIndex);
                String[] values = {"OWASP Juice Shop", data.email(), "NOT STORED", data.securityQuestion(),
                        "NOT STORED", "Automated dynamic checkout", OffsetDateTime.now(ZoneId.of("Asia/Karachi")).toString(),
                        "CREATED", "Password and security answer intentionally omitted"};
                for (int i = 0; i < values.length; i++) row.createCell(i).setCellValue(values[i]);
                try (OutputStream output = Files.newOutputStream(workbookPath)) { workbook.write(output); }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to append generated user to " + workbookPath, exception);
        }
    }

    private Workbook load(Path path) throws IOException {
        try (InputStream input = Files.newInputStream(path)) { return WorkbookFactory.create(input); }
    }

    private void ensureHeaders(Sheet sheet) {
        Row header = sheet.getRow(0);
        if (header == null) header = sheet.createRow(0);
        for (int i = 0; i < HEADERS.length; i++) {
            if (header.getCell(i) == null || header.getCell(i).getStringCellValue().isBlank()) header.createCell(i).setCellValue(HEADERS[i]);
        }
    }
}
