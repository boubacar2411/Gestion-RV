package com.app.facturation.service;

import com.app.facturation.model.Invoice;
import com.app.facturation.model.InvoiceItem;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExcelService {
    public byte[] generateExcel(List<Invoice> invoices) throws Exception {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Bilan Mensuel");

        Row headerRow = sheet.createRow(0);
        String[] columns = {"Date", "N° Facture", "Désignation", "Qté", "Catégorie", "Total Ligne"};
        
        CellStyle headerStyle = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        headerStyle.setFont(font);

        for (int i = 0; i < columns.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(columns[i]);
            cell.setCellStyle(headerStyle);
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        int rowNum = 1;
        
        for (Invoice inv : invoices) {
            for (InvoiceItem item : inv.getItems()) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(inv.getCreatedAt().format(formatter));
                row.createCell(1).setCellValue(inv.getInvoiceNumber());
                row.createCell(2).setCellValue(item.getDesignation());
                row.createCell(3).setCellValue(item.getQuantity());
                row.createCell(4).setCellValue(item.getCategory() != null ? item.getCategory().name() : "");
                row.createCell(5).setCellValue(item.getUnitPrice() * item.getQuantity());
            }
        }
        
        for (int i = 0; i < columns.length; i++) {
            sheet.autoSizeColumn(i);
        }
        
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        workbook.write(bos);
        workbook.close();
        return bos.toByteArray();
    }
}
