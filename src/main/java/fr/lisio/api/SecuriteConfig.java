package fr.lisio.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

/**
 * Le site et la lecture de l'API sont publics ; toute écriture demande le compte enseignant.
 * Sans mot de passe configuré (ENSEIGNANT_MOT_DE_PASSE), aucun compte n'existe : l'écriture est fermée.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication // absent des tests de la seule couche données
public class SecuriteConfig {

    @Bean
    SecurityFilterChain filtres(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/moi").hasRole("ENSEIGNANT")
                        .requestMatchers(HttpMethod.GET, "/**").permitAll()
                        .requestMatchers(HttpMethod.HEAD, "/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .anyRequest().hasRole("ENSEIGNANT"))
                // Pas de fenêtre du navigateur : l'interface ajoute l'en-tête elle-même. Le navigateur ne l'envoie donc
                // jamais seul et aucune session n'existe : une page tierce ne peut pas agir au nom de l'enseignant (CSRF).
                .httpBasic(b -> b.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(c -> c.disable())
                .build();
    }

    @Bean
    PasswordEncoder encodeur() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService comptes(PasswordEncoder encodeur, @Value("${ENSEIGNANT_MOT_DE_PASSE:}") String motDePasse) {
        var comptes = new InMemoryUserDetailsManager();
        if (!motDePasse.isBlank()) {
            comptes.createUser(User.withUsername("enseignant").password(encodeur.encode(motDePasse))
                    .roles("ENSEIGNANT").build());
        }
        return comptes;
    }
}
