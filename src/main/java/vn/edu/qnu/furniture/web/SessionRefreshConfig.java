package vn.edu.qnu.furniture.web;

import java.util.Set;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import vn.edu.qnu.furniture.accounts.AccountService;

/**
 * Buoc dang nhap lai khi tai khoan dang dung bi xoa hoac doi vai tro (BR-09).
 */
@Configuration
public class SessionRefreshConfig implements WebMvcConfigurer {

    private final AccountService accountService;

    public SessionRefreshConfig(AccountService accountService) {
        this.accountService = accountService;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request,
                                     HttpServletResponse response,
                                     Object handler) throws Exception {
                Authentication auth = SecurityContextHolder.getContext().getAuthentication();
                if (auth == null || auth instanceof AnonymousAuthenticationToken) {
                    return true;
                }
                Set<String> roles = auth.getAuthorities().stream()
                        .map(a -> a.getAuthority().replaceFirst("^ROLE_", ""))
                        .collect(Collectors.toSet());
                // Tai khoan khong co trong CSDL (vi du nguoi dung gia trong test) thi bo qua.
                if (accountService.findByUsername(auth.getName()).isEmpty()
                        || accountService.isSessionStillValid(auth.getName(), roles)) {
                    return true;
                }
                new SecurityContextLogoutHandler().logout(request, response, auth);
                response.sendRedirect(request.getContextPath() + "/login?changed");
                return false;
            }
        }).excludePathPatterns("/login", "/css/**", "/js/**", "/images/**", "/error", "/access-denied");
    }
}
