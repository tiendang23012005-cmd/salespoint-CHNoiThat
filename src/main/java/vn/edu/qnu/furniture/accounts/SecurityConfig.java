package vn.edu.qnu.furniture.accounts;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Cau hinh bao mat va phan quyen phia may chu (package accounts theo class-glossary.md muc 5).
 * Tuan thu FR-01, FR-02, BR-09, NFR-02, NFR-03.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final RoleBasedAuthSuccessHandler successHandler;

    public SecurityConfig(RoleBasedAuthSuccessHandler successHandler) {
        this.successHandler = successHandler;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/h2-console/**")
                )
                .headers(headers -> headers
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/register", "/css/**", "/js/**", "/images/**",
                                "/access-denied", "/error").permitAll()

                        // URL chi danh cho QUAN LY (BR-09)
                        .requestMatchers("/manager/**", "/products/manage/**", "/inventory/import/**",
                                "/orders/all/**", "/h2-console/**").hasRole(Roles.MANAGER_NAME)

                        // URL chi danh cho NHAN VIEN BAN HANG (BR-09, GD-12)
                        .requestMatchers("/employee/**", "/cart/**", "/checkout/**")
                                .hasRole(Roles.EMPLOYEE_NAME)

                        // URL chung cho ca 2 vai tro da dang nhap
                        .requestMatchers("/dashboard", "/account/**", "/products/**", "/inventory/**",
                                "/orders/**").hasAnyRole(Roles.MANAGER_NAME, Roles.EMPLOYEE_NAME)

                        .anyRequest().authenticated()
                )
                .formLogin(login -> login
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .usernameParameter("username")
                        .passwordParameter("password")
                        .successHandler(successHandler)
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/access-denied")
                );

        return http.build();
    }
}
