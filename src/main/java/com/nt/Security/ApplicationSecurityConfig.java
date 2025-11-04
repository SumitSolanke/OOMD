package com.nt.Security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
public class ApplicationSecurityConfig {

    private final PasswordEncoder passwordEncoder;

    @Autowired
    public ApplicationSecurityConfig(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    // ✅ Replaces userDetailsService() method
    @Bean
    public UserDetailsService userDetailsService() {
        UserDetails admin = User.builder()
                .username("ADMIN")
                .password(passwordEncoder.encode("test123"))
                .roles("ADMIN")
                .build();

        return new InMemoryUserDetailsManager(admin);
    }

    // ✅ Replaces configure(HttpSecurity http)
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    // Keep CSRF enabled but ignore the specific AJAX endpoints that are called by the static JS
    // so the POST from /home.html (fetch('/data')) succeeds without a CSRF token.
    // NOTE: This is a narrower exception than disabling CSRF globally. For best security,
    // either include CSRF tokens in your AJAX requests or selectively expose only the
    // endpoints that truly need to be public.
    http.csrf(csrf -> csrf.ignoringRequestMatchers(
        new AntPathRequestMatcher("/data"),
        new AntPathRequestMatcher("/email")
    ));

    http
            .authorizeHttpRequests(auth -> auth
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .defaultSuccessUrl("/index", true)
            )
            .logout(logout -> logout
                .clearAuthentication(true)
            );

        return http.build();
    }
}
