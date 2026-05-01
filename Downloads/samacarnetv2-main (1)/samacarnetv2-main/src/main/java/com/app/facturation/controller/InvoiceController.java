package com.app.facturation.controller;

import com.app.facturation.model.*;
import com.app.facturation.repository.InvoiceRepository;
import com.app.facturation.repository.UserRepository;
import com.app.facturation.service.PdfService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class InvoiceController {

    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;
    private final PdfService pdfService;

    public InvoiceController(InvoiceRepository invoiceRepository, UserRepository userRepository,
            PdfService pdfService) {
        this.invoiceRepository = invoiceRepository;
        this.userRepository = userRepository;
        this.pdfService = pdfService;
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return userRepository.findByPhoneNumber(auth.getName()).orElse(null);
    }

    @GetMapping("/")
    public String index(Model model) {
        User user = getCurrentUser();
        if (user == null)
            return "redirect:/login";

        // FORCER le rôle SUPER_ADMIN pour le compte n°1 par sécurité
        if (user.getId() == 1L && user.getRole() != Role.SUPER_ADMIN) {
            user.setRole(Role.SUPER_ADMIN);
            userRepository.save(user);
        }

        model.addAttribute("user", user);
        model.addAttribute("store", user.getStore());
        return "index";
    }

    @PostMapping("/invoice/generate")
    public Object generateInvoice(@ModelAttribute InvoiceDto invoiceDto) {
        User currentUser = getCurrentUser();

        // 1. Check quota FIRST
        if (currentUser.getInvoiceQuota() <= 0) {
            return new org.springframework.web.servlet.ModelAndView("quota-error");
        }

        if (invoiceDto.getClientName() == null || invoiceDto.getClientName().trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Le nom du client est obligatoire.".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }

        Store store = currentUser.getStore();

        Invoice invoice = new Invoice();
        invoice.setStore(store);
        invoice.setCreatedBy(currentUser);
        invoice.setClientName(invoiceDto.getClientName());
        invoice.setPaymentMethod(invoiceDto.getPaymentMethod());
        try {
            if (invoiceDto.getInvoiceDate() != null && !invoiceDto.getInvoiceDate().isEmpty()) {
                invoice.setCreatedAt(java.time.LocalDateTime.parse(invoiceDto.getInvoiceDate()));
            }
        } catch (Exception e) {
            // default is already set in the entity constructor
        }

        // Temporary unique invoice number until we get the real DB ID
        invoice.setInvoiceNumber("FAC-TMP-" + java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase());

        double totalAmount = 0.0;

        if (invoiceDto.getItems() != null) {
            for (InvoiceDto.ItemDto dtoItem : invoiceDto.getItems()) {
                if (dtoItem.getDesignation() == null || dtoItem.getDesignation().isEmpty())
                    continue;

                InvoiceItem item = new InvoiceItem();
                item.setDesignation(dtoItem.getDesignation());
                item.setQuantity(dtoItem.getQuantity() != null ? dtoItem.getQuantity() : 1);
                item.setUnitPrice(dtoItem.getUnitPrice() != null ? dtoItem.getUnitPrice() : 0.0);
                item.setCategory(dtoItem.getCategory() != null ? dtoItem.getCategory() : Category.QUINCAILLERIE);
                item.setInvoice(invoice);

                invoice.getItems().add(item);
                totalAmount += (item.getQuantity() * item.getUnitPrice());
            }
        }

        invoice.setTotalAmount(totalAmount);

        // Save to Database to get the unique, thread-safe auto-incremented ID
        if (invoice.getItems().size() > 0) {
            invoiceRepository.save(invoice);

            // Update invoice number using the unique DB ID (Race-condition free and
            // ultra-fast)
            invoice.setInvoiceNumber(
                    "FAC-" + java.time.Year.now().getValue() + "-" + String.format("%04d", invoice.getId()));
            invoiceRepository.save(invoice);
        }

        try {
            byte[] pdfBytes = pdfService.generateInvoicePdf(invoice, invoiceDto.getFormat());

            // Deduct quota and save user
            currentUser.setInvoiceQuota(currentUser.getInvoiceQuota() - 1);
            userRepository.save(currentUser);

            // Make client name safe for filenames
            String safeClientName = (invoice.getClientName() != null && !invoice.getClientName().trim().isEmpty())
                    ? invoice.getClientName().trim().replaceAll("[^a-zA-Z0-9éèàç.-]", "_")
                    : "Comptant";

            String fileName = "FAC-" + safeClientName + ".pdf";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.add("Content-Disposition", "attachment; filename=\"" + fileName + "\"");

            return ResponseEntity.ok().headers(headers).body(pdfBytes);
        } catch (Exception e) {
            throw new RuntimeException("Erreur de génération PDF", e);
        }
    }

    @GetMapping("/invoice/{id}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable Long id, @RequestParam(defaultValue = "A4") String format) {
        User currentUser = getCurrentUser();
        Invoice invoice = invoiceRepository.findByIdWithDetails(id).orElse(null);
        
        if (invoice == null || !invoice.getStore().getId().equals(currentUser.getStore().getId())) {
            return ResponseEntity.status(403).body("Accès refusé.".getBytes());
        }

        try {
            byte[] pdfBytes = pdfService.generateInvoicePdf(invoice, format);
            
            String safeClientName = (invoice.getClientName() != null && !invoice.getClientName().trim().isEmpty())
                    ? invoice.getClientName().trim().replaceAll("[^a-zA-Z0-9éèàç.-]", "_")
                    : "Comptant";
            String fileName = invoice.getInvoiceNumber() + "_" + safeClientName + ".pdf";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            // inline au lieu de attachment pour permettre la prévisualisation/téléchargement au choix
            headers.setContentDispositionFormData("inline", fileName);

            return ResponseEntity.ok().headers(headers).body(pdfBytes);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(("Erreur: " + e.getMessage()).getBytes());
        }
    }

    @GetMapping("/invoice/{id}/view")
    public String viewInvoiceHtml(@PathVariable Long id, Model model) {
        User currentUser = getCurrentUser();
        Invoice invoice = invoiceRepository.findByIdWithDetails(id).orElse(null);
        
        if (invoice == null || !invoice.getStore().getId().equals(currentUser.getStore().getId())) {
            return "redirect:/dashboard";
        }
        
        model.addAttribute("invoice", invoice);
        model.addAttribute("store", invoice.getStore());
        // Affiche la facture brute A4
        return "invoice-a4";
    }
}
