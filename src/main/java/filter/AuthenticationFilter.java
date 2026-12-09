package filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Guards every staff URL:
 *  - /admin/*     only for role ADMIN
 *  - /responder/* only for role RESPONDER
 * Also blocks forged POST forms (CSRF token) and stops browsers caching staff pages.
 */
@WebFilter(urlPatterns = {"/admin/*", "/responder/*"})
public class AuthenticationFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI().substring(req.getContextPath().length());
        String required = path.startsWith("/admin") ? "ADMIN" : "RESPONDER";

        HttpSession session = req.getSession(false);
        Object role = (session == null) ? null : session.getAttribute("userRole");
        if (!required.equals(role)) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);

        if ("POST".equalsIgnoreCase(req.getMethod())) {
            req.setCharacterEncoding("UTF-8");   // must be set before the first getParameter
            Object expected = session.getAttribute("csrf");
            String sent = req.getParameter("csrf");
            if (expected == null || sent == null || !expected.equals(sent)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing form token.");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
