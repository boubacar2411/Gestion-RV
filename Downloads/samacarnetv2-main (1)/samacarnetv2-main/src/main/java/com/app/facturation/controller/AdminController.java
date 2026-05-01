package com.app.facturation.controller;

import com.app.facturation.model.User;
import com.app.facturation.repository.UserRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserRepository userRepository;

    public AdminController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public static boolean registrationEnabled = true;

    @GetMapping("/users")
    public String listUsers(Model model) {
        List<User> users = userRepository.findAll();
        model.addAttribute("users", users);
        model.addAttribute("registrationEnabled", registrationEnabled);
        return "admin-users";
    }

    @PostMapping("/toggle-registration")
    public String toggleRegistration() {
        registrationEnabled = !registrationEnabled;
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/logo")
    public String uploadLogo(@PathVariable Long id, @org.springframework.web.bind.annotation.RequestParam("logo") org.springframework.web.multipart.MultipartFile logo) {
        userRepository.findById(id).ifPresent(user -> {
            if (user.getStore() != null && !logo.isEmpty()) {
                try {
                    String base64 = java.util.Base64.getEncoder().encodeToString(logo.getBytes());
                    user.getStore().setLogoBase64("data:" + logo.getContentType() + ";base64," + base64);
                    userRepository.save(user);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/toggle-status")
    public String toggleStatus(@PathVariable Long id) {
        userRepository.findById(id).ifPresent(user -> {
            if (user.getId() != 1L) { // Prevent toggling the first admin
                user.setActive(!user.isActive());
                userRepository.save(user);
            }
        });
        return "redirect:/admin/users";
    }
}
