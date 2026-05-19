package com.example.freddownloader;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ExcelExporter {
    private ExcelExporter() {
    }

    public static void export(ObservationResult result, Path path) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {
            writeMetadataSheet(workbook, result);
            writeObservationSheet(workbook, result);
            try (OutputStream outputStream = Files.newOutputStream(path)) {
                workbook.write(outputStream);
            }
        }
    }

    private static void writeMetadataSheet(Workbook workbook, ObservationResult result) {
        Sheet sheet = workbook.createSheet("Metadata");
        writePair(sheet, 0, "Series ID", result.series().id());
        writePair(sheet, 1, "Title", result.series().title());
        writePair(sheet, 2, "Frequency", result.series().frequency());
        writePair(sheet, 3, "Units", result.series().units());
        writePair(sheet, 4, "Seasonal Adjustment", result.series().seasonalAdjustment());
        writePair(sheet, 5, "Observation Start", result.series().observationStart());
        writePair(sheet, 6, "Observation End", result.series().observationEnd());
        writePair(sheet, 7, "Last Updated", result.series().lastUpdated());
        writePair(sheet, 8, "Popularity", Integer.toString(result.series().popularity()));
        writePair(sheet, 9, "Requested Units", result.request().units());
        writePair(sheet, 10, "Requested Frequency", result.request().frequency());
        writePair(sheet, 11, "Aggregation Method", result.request().aggregationMethod());
        writePair(sheet, 12, "Sort Order", result.request().sortOrder());
        writePair(sheet, 13, "Notes", result.series().notes());
        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
    }

    private static void writeObservationSheet(Workbook workbook, ObservationResult result) {
        Sheet sheet = workbook.createSheet("Observations");
        Row header = sheet.createRow(0);
        header.createCell(0).setCellValue("Date");
        header.createCell(1).setCellValue("Value");
        header.createCell(2).setCellValue("Raw Value");

        CreationHelper creationHelper = workbook.getCreationHelper();
        CellStyle dateStyle = workbook.createCellStyle();
        dateStyle.setDataFormat(creationHelper.createDataFormat().getFormat("yyyy-mm-dd"));

        int rowIndex = 1;
        for (FredObservation observation : result.observations()) {
            Row row = sheet.createRow(rowIndex++);
            Cell dateCell = row.createCell(0);
            dateCell.setCellValue(java.sql.Date.valueOf(observation.date()));
            dateCell.setCellStyle(dateStyle);
            if (observation.numericValue().isPresent()) {
                row.createCell(1).setCellValue(observation.numericValue().getAsDouble());
            }
            row.createCell(2).setCellValue(observation.rawValue());
        }
        sheet.autoSizeColumn(0);
        sheet.autoSizeColumn(1);
        sheet.autoSizeColumn(2);
    }

    private static void writePair(Sheet sheet, int rowIndex, String key, String value) {
        Row row = sheet.createRow(rowIndex);
        row.createCell(0).setCellValue(key);
        row.createCell(1).setCellValue(value == null ? "" : value);
    }
}
