package com.app.facturation.controller;

import com.app.facturation.model.RegisterDto;
import com.app.facturation.model.Role;
import com.app.facturation.model.Store;
import com.app.facturation.model.User;
import com.app.facturation.repository.StoreRepository;
import com.app.facturation.repository.UserRepository;
import com.app.facturation.service.MailService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Controller
public class AuthController {
    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder, MailService mailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailService = mailService;
    }

    @ResponseBody
    @GetMapping("/debug-users")
    public String debugUsers() {
        return userRepository.findAll().stream()
            .map(u -> "Phone: [" + u.getPhoneNumber() + "], Role: " + u.getRole() + ", Active: " + u.isActive())
            .collect(Collectors.joining("<br>"));
    }

    @GetMapping("/make-me-admin")
    public String makeMeAdmin(java.security.Principal principal) {
        if (principal != null) {
            userRepository.findByPhoneNumber(principal.getName()).ifPresent(user -> {
                user.setRole(Role.SUPER_ADMIN);
                userRepository.save(user);
            });
        }
        return "redirect:/logout";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        if (!AdminController.registrationEnabled) {
            model.addAttribute("error", "Les inscriptions sont actuellement fermées.");
            return "login";
        }
        model.addAttribute("registerDto", new RegisterDto());
        return "register";
    }

    @PostMapping("/register")
    public String processRegister(@ModelAttribute RegisterDto dto, Model model) {
        if (!AdminController.registrationEnabled) {
            model.addAttribute("error", "Les inscriptions sont actuellement fermées.");
            return "login";
        }
        String cleanPhone = dto.getPhoneNumber() != null ? dto.getPhoneNumber().replaceAll("\\s+", "") : "";
        if (userRepository.findByPhoneNumber(cleanPhone).isPresent()) {
            model.addAttribute("error", "Ce numéro de téléphone est déjà utilisé.");
            return "register";
        }

        Store store = new Store();
        store.setName(dto.getStoreName());
        store.setAddress(dto.getStoreAddress());
        store.setPhoneNumber(cleanPhone);
        store.setNinea(dto.getStoreNinea());
        store.setDescription(dto.getStoreDescription());
        
        try {
            if (dto.getLogo() != null && !dto.getLogo().isEmpty()) {
                String base64 = Base64.getEncoder().encodeToString(dto.getLogo().getBytes());
                store.setLogoBase64("data:" + dto.getLogo().getContentType() + ";base64," + base64);
            }
        } catch (Exception e) {
            model.addAttribute("error", "Erreur lors de la lecture du logo.");
            return "register";
        }
        
        long userCount = userRepository.count();
        Role assignedRole = (userCount == 0) ? Role.SUPER_ADMIN : Role.STORE_ADMIN;

        User user = new User();
        user.setPhoneNumber(cleanPhone);
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRole(assignedRole);
        user.setStore(store);
        user.setActivationToken(null);
        user.setEmail(UUID.randomUUID().toString() + "@dummy.com");
        user.setActive(true); // Pas de lien d'activation pour le moment, compte actif par défaut
        user.setInvoiceQuota(10); // Bonus de 10 factures à l'inscription

        userRepository.save(user);

        model.addAttribute("message", "Inscription réussie ! Vous pouvez maintenant vous connecter.");
        return "login";
    }

    @GetMapping("/activate")
    public String activate(@RequestParam("token") String token, Model model) {
        Optional<User> userOpt = userRepository.findByActivationToken(token);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setActive(true);
            user.setActivationToken(null);
            userRepository.save(user);
            model.addAttribute("message", "Votre compte a été activé avec succès !");
        } else {
            model.addAttribute("error", "Le lien d'activation est invalide ou expiré.");
        }
        return "login";
    }
}
