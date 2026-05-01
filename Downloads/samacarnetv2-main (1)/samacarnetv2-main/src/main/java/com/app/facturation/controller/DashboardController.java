package com.app.facturation.controller;

import com.app.facturation.model.Category;
import com.app.facturation.model.Invoice;
import com.app.facturation.model.InvoiceItem;
import com.app.facturation.model.User;
import com.app.facturation.repository.InvoiceRepository;
import com.app.facturation.repository.UserRepository;
import com.app.facturation.service.ExcelService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Controller
public class DashboardController {

    private final InvoiceRepository invoiceRepository;
    private final UserRepository userRepository;
    private final ExcelService excelService;

    public DashboardController(InvoiceRepository invoiceRepository, UserRepository userRepository, ExcelService excelService) {
        this.invoiceRepository = invoiceRepository;
        this.userRepository = userRepository;
        this.excelService = excelService;
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return userRepository.findByPhoneNumber(auth.getName()).orElse(null);
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(value = "month", required = false) String monthStr, 
                            @RequestParam(value = "search", required = false) String search,
                            @RequestParam(value = "vendeur", required = false) String vendeur,
                            Model model) {
        User user = getCurrentUser();
        if (user == null) return "redirect:/login";

        YearMonth ym = (monthStr != null && !monthStr.isEmpty()) ? YearMonth.parse(monthStr) : YearMonth.now();
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.atEndOfMonth().atTime(23, 59, 59);

        if (search != null && search.trim().isEmpty()) search = null;
        if (vendeur != null && vendeur.trim().isEmpty()) vendeur = null;

        List<Invoice> invoices = invoiceRepository.findDashboardInvoices(user.getStore().getId(), start, end, search, vendeur);

        double totalCa = 0;
        double caQuincaillerie = 0;
        double caMultiservice = 0;
        int nbFactures = invoices.size();

        for (Invoice inv : invoices) {
            totalCa += inv.getTotalAmount();
            for(InvoiceItem item : inv.getItems()) {
                double lineTotal = item.getQuantity() * item.getUnitPrice();
                if(item.getCategory() == Category.QUINCAILLERIE) caQuincaillerie += lineTotal;
                if(item.getCategory() == Category.MULTISERVICE) caMultiservice += lineTotal;
            }
        }

        double panierMoyen = nbFactures > 0 ? (totalCa / nbFactures) : 0;

        model.addAttribute("invoices", invoices);
        model.addAttribute("totalCa", totalCa);
        model.addAttribute("caQuincaillerie", caQuincaillerie);
        model.addAttribute("caMultiservice", caMultiservice);
        model.addAttribute("nbFactures", nbFactures);
        model.addAttribute("panierMoyen", panierMoyen);
        model.addAttribute("currentMonth", ym.toString());
        model.addAttribute("search", search);
        model.addAttribute("vendeur", vendeur);
        model.addAttribute("store", user.getStore());

        return "dashboard";
    }

    @GetMapping("/dashboard/export")
    public ResponseEntity<byte[]> exportExcel(@RequestParam(value = "month", required = false) String monthStr) {
        User user = getCurrentUser();
        
        YearMonth ym = (monthStr != null && !monthStr.isEmpty()) ? YearMonth.parse(monthStr) : YearMonth.now();
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.atEndOfMonth().atTime(23, 59, 59);

        List<Invoice> invoices = invoiceRepository.findDashboardInvoices(user.getStore().getId(), start, end, null, null);

        try {
            byte[] excelContent = excelService.generateExcel(invoices);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.add("Content-Disposition", "attachment; filename=bilan_" + ym.toString() + ".xlsx");
            return ResponseEntity.ok().headers(headers).body(excelContent);
        } catch (Exception e) {
            throw new RuntimeException("Erreur d'export Excel", e);
        }
    }
}
