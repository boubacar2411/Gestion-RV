package com.app.facturation.service;

import com.app.facturation.model.Invoice;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.xhtmlrenderer.pdf.ITextRenderer;

import java.io.ByteArrayOutputStream;

@Service
public class PdfService {

    private final SpringTemplateEngine templateEngine;

    public PdfService(SpringTemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    @jakarta.annotation.PostConstruct
    public void warmupPdfEngine() {
        try {
            // Warm-up to load Flying Saucer fonts and CSS caches
            // Eliminates the few seconds delay on the first invoice generation
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString("<html><body><p>init</p></body></html>");
            renderer.layout();
            renderer.createPDF(new java.io.ByteArrayOutputStream());
        } catch (Exception e) {
            // Ignore safely
        }
    }

    public byte[] generateInvoicePdf(Invoice invoice, String format) throws Exception {
        Context context = new Context();
        context.setVariable("invoice", invoice);
        context.setVariable("store", invoice.getStore());

        String logoUrl = null;
        java.io.File tempLogoFile = null;
        if (invoice.getStore() != null && invoice.getStore().getLogoBase64() != null) {
            try {
                String base64Data = invoice.getStore().getLogoBase64();
                if (base64Data.contains(",")) {
                    base64Data = base64Data.split(",")[1];
                }
                byte[] imageBytes = java.util.Base64.getDecoder().decode(base64Data);
                tempLogoFile = java.io.File.createTempFile("store_logo_", ".png");
                java.nio.file.Files.write(tempLogoFile.toPath(), imageBytes);
                logoUrl = tempLogoFile.toURI().toURL().toString();
            } catch (Exception e) {
                // Ignore gracefully
            }
        }
        context.setVariable("logoUrl", logoUrl);

        String templateName = "80mm".equals(format) ? "invoice-80mm" : "invoice-a4";
        String html = templateEngine.process(templateName, context);

        try {
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString(html);
            renderer.layout();
            renderer.createPDF(outputStream);
            return outputStream.toByteArray();
        } finally {
            if (tempLogoFile != null && tempLogoFile.exists()) {
                tempLogoFile.delete();
            }
        }
    }
}
