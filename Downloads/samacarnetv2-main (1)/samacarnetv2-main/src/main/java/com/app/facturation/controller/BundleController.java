package com.app.facturation.controller;

import com.app.facturation.model.User;
import com.app.facturation.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;
import java.util.HashMap;
import com.app.facturation.service.PayTechService;

@Controller
public class BundleController {

    private final UserRepository userRepository;
    private final PayTechService payTechService;

    public BundleController(UserRepository userRepository, PayTechService payTechService) {
        this.userRepository = userRepository;
        this.payTechService = payTechService;
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return userRepository.findByPhoneNumber(auth.getName()).orElse(null);
    }

    @GetMapping("/carnets")
    public String viewBundles(Model model) {
        User user = getCurrentUser();
        if (user == null) return "redirect:/login";

        model.addAttribute("user", user);
        return "carnets";
    }

    @PostMapping("/api/carnets/buy")
    public ResponseEntity<Map<String, String>> buyBundle(@RequestParam("amount") int amount) {
        User user = getCurrentUser();
        Map<String, String> jsonResponse = new HashMap<>();
        
        if (user == null) {
            jsonResponse.put("error", "Utilisateur non connecté");
            return ResponseEntity.status(401).body(jsonResponse);
        }

        // Vérification des montants valides
        if (amount != 25 && amount != 50 && amount != 150) {
            jsonResponse.put("error", "Montant de carnet invalide");
            return ResponseEntity.badRequest().body(jsonResponse);
        }

        // Créer le paiement PayTech
        try {
            String redirectUrl = payTechService.createPaymentUrl(user.getId(), amount);
            
            if (redirectUrl != null) {
                jsonResponse.put("redirect_url", redirectUrl);
                return ResponseEntity.ok(jsonResponse);
            } else {
                jsonResponse.put("error", "Erreur inconnue lors de la création du paiement PayTech");
                return ResponseEntity.status(500).body(jsonResponse);
            }
        } catch (Exception e) {
            jsonResponse.put("error", e.getMessage());
            return ResponseEntity.status(500).body(jsonResponse);
        }
    }

    // IPN (Instant Payment Notification) Webhook appelé par PayTech
    @PostMapping("/api/payment/ipn")
    public ResponseEntity<String> paytechIpn(@RequestParam Map<String, String> payload) {
        String typeEvent = payload.get("type_event");
        
        // sale_complete signifie que le paiement a été effectué avec succès
        if ("sale_complete".equals(typeEvent)) {
            String customField = payload.get("custom_field");
            
            if (customField != null && customField.contains("_")) {
                String[] parts = customField.split("_");
                try {
                    Long userId = Long.parseLong(parts[0]);
                    int invoiceCount = Integer.parseInt(parts[1]);
                    
                    userRepository.findById(userId).ifPresent(user -> {
                        user.setInvoiceQuota(user.getInvoiceQuota() + invoiceCount);
                        userRepository.save(user);
                    });
                } catch (Exception e) {
                    System.err.println("Erreur de format custom_field IPN: " + customField);
                }
            }
        }
        return ResponseEntity.ok("IPN Reçu");
    }

    // Page de succès après redirection par PayTech
    @GetMapping("/api/payment/success")
    public String paymentSuccess() {
        // Rediriger vers l'accueil ou le tableau de bord avec un flag
        return "redirect:/?payment=success";
    }
}
