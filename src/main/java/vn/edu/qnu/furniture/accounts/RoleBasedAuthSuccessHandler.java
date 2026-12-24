package vn.edu.qnu.furniture.accounts;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * Dieu huong ve Dashboard rieng tuy vai tro sau khi dang nhap thanh cong (FR-01).
 */
@Component
public class RoleBasedAuthSuccessHandler implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        boolean isManager = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + Roles.MANAGER_NAME));
        boolean isEmployee = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + Roles.EMPLOYEE_NAME));

        String contextPath = request.getContextPath();
        if (isManager) {
            response.sendRedirect(contextPath + "/manager/dashboard");
        } else if (isEmployee) {
            response.sendRedirect(contextPath + "/employee/dashboard");
        } else {
            response.sendRedirect(contextPath + "/dashboard");
        }
    }
}
