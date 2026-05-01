package com.app.facturation.config;

import com.app.facturation.model.User;
import com.app.facturation.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.Collections;

@Configuration
public class CustomUserDetailsService {

    @Bean
    public UserDetailsService userDetailsService(UserRepository userRepository) {
        return username -> {
            try {
                String cleanUsername = username != null ? username.replaceAll("\\s+", "") : "";
                System.out.println("TENTATIVE DE CONNEXION AVEC LE NUMERO : " + cleanUsername);
                
                User user = userRepository.findByPhoneNumber(cleanUsername)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found"));
                
                System.out.println("UTILISATEUR TROUVÉ ! Vérification du mot de passe...");
                return new org.springframework.security.core.userdetails.User(
                    user.getPhoneNumber(),
                    user.getPassword(),
                    user.isActive(), // enabled
                    true, // accountNonExpired
                    true, // credentialsNonExpired
                    true, // accountNonLocked
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
                );
            } catch (UsernameNotFoundException ex) {
                System.out.println("ECHEC DE CONNEXION : Utilisateur non trouvé.");
                throw ex;
            } catch (Exception e) {
                System.out.println("ECHEC DE CONNEXION : Erreur inattendue : " + e.getMessage());
                throw new UsernameNotFoundException("Erreur inattendue", e);
            }
        };
    }
}
