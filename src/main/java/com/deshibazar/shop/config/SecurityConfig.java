package com.deshibazar.shop.config;

import com.deshibazar.shop.repository.UserRepository;
import com.deshibazar.shop.service.UserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private static final String CONTENT_SECURITY_POLICY = "default-src 'self'; img-src 'self' data:; "
            + "object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, LoginSuccessHandler loginSuccessHandler) throws Exception {
        return http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")
                        .requestMatchers("/checkout", "/checkout/**", "/orders", "/orders/**",
                                "/profile", "/profile/**").authenticated()
                        // The rest is the public shop. Unknown addresses must reach the 404 page.
                        .anyRequest().permitAll())
                .formLogin(login -> login.loginPage("/login").usernameParameter("email")
                        .successHandler(loginSuccessHandler).failureUrl("/login?error"))
                .logout(logout -> logout.logoutSuccessUrl("/?logout"))
                .csrf(Customizer.withDefaults())
                .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY)))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return email -> users.findByEmail(UserService.normaliseEmail(email)).map(ShopUser::new)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown email"));
    }
}
