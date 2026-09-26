package com.bookstore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.expression.WebExpressionAuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.http.HttpMethod;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    
    private final CustomUserDetailsService userDetailsService;

    public SecurityConfig(CustomUserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new PasswordEncoder() {
            @Override
            public String encode(CharSequence rawPassword) {
                return rawPassword.toString();
            }

            @Override
            public boolean matches(CharSequence rawPassword, String storedPassword) {
                return rawPassword.toString().equals(storedPassword);
            }
        };
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(authz -> authz
                // ✅ CHO PHÉP TRUY CẬP TRANG CHỦ VÀ CÁC TRANG PUBLIC
                .requestMatchers("/", "/home", "/about", "/contact",
                                "/category/**", "/search/**").permitAll()
                .requestMatchers("/books/create", "/books/save", "/books/edit/**",
                                "/books/update/**", "/books/delete/**").hasRole("STAFF")
                .requestMatchers(HttpMethod.GET, "/books", "/books/**")
                    .access(new WebExpressionAuthorizationManager("!hasRole('ADMIN')"))
                .requestMatchers("/auth/login", "/auth/register").permitAll()
                .requestMatchers("/css/**", "/js/**", "/images/**", "/uploads/**", 
                                "/webjars/**", "/favicon.ico").permitAll()
                
                // ✅ CÁC TRANG CẦN ĐĂNG NHẬP
                .requestMatchers("/cart/**", "/checkout/**").hasRole("CUSTOMER")
                .requestMatchers("/orders/**", "/borrow/**").hasAnyRole("CUSTOMER", "STAFF", "ADMIN")
                .requestMatchers("/user/**").hasAnyRole("ADMIN", "STAFF", "CUSTOMER")
                
                // ✅ ADMIN DASHBOARD
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/staff/**").hasAnyRole("ADMIN", "STAFF")
                
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/auth/login")
                .successHandler((request, response, authentication) -> {
                    if (hasRole(authentication, "ADMIN")) {
                        response.sendRedirect("/admin/dashboard");
                    } else if (hasRole(authentication, "STAFF")) {
                        response.sendRedirect("/staff/dashboard");
                    } else {
                        response.sendRedirect("/");
                    }
                })
                .failureUrl("/auth/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .rememberMe(remember -> remember
                .key("uniqueAndSecretKey")
                .tokenValiditySeconds(86400 * 7) // 7 days
                .userDetailsService(userDetailsService)
            )
            .authenticationProvider(authenticationProvider());
        
        return http.build();
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
            .anyMatch(authority -> ("ROLE_" + role).equals(authority.getAuthority()));
    }
}