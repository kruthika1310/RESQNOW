package controller;

import java.io.IOException;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.util.Base64;

import dao.AdminDAO;
import dao.ResponderDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.Admin;
import model.Responder;
import util.PasswordUtil;
import websocket.AlertEndpoint;

/** Login for admins and responders. Citizens never log in. */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String VIEW = "/WEB-INF/views/login.jsp";
    // Checked when the email is unknown, so the response time does not reveal which emails exist
    private static final String DUMMY_HASH = PasswordUtil.hash("not-a-real-password");

    private final AdminDAO adminDAO = new AdminDAO();
    private final ResponderDAO responderDAO = new ResponderDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession s = req.getSession(false);
        if (s != null && s.getAttribute("userRole") != null) {
            resp.sendRedirect(req.getContextPath() + home((String) s.getAttribute("userRole")));
            return;
        }
       String requestedRole = req.getParameter("role");

req.setAttribute(
    "role",
    "responder".equalsIgnoreCase(requestedRole)
        ? "RESPONDER"
        : "ADMIN"
);

req.setAttribute("loggedOut", "1".equals(req.getParameter("out")));
        req.getRequestDispatcher(VIEW).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String role = "responder".equals(req.getParameter("role")) ? "RESPONDER" : "ADMIN";
        String email = req.getParameter("email") == null ? "" : req.getParameter("email").trim().toLowerCase();
        String password = req.getParameter("password") == null ? "" : req.getParameter("password");
        req.setAttribute("email", email);
        req.setAttribute("role", role);

        try {
            int id = 0;
            String name = null;
            String hash = DUMMY_HASH;
            if ("ADMIN".equals(role)) {
                Admin a = adminDAO.findByEmail(email);
                if (a != null) { id = a.getId(); name = a.getFullName(); hash = a.getPasswordHash(); }
            } else {
                Responder r = responderDAO.findByEmail(email);
                if (r != null) { id = r.getId(); name = r.getFullName(); hash = r.getPasswordHash(); }
            }
            boolean ok = PasswordUtil.verify(password, hash) && name != null;
            if (!ok) {
                req.setAttribute("error", "Invalid email or password.");
                req.getRequestDispatcher(VIEW).forward(req, resp);
                return;
            }

            // New session after login (prevents session fixation)
            HttpSession old = req.getSession(false);
            if (old != null) old.invalidate();
            HttpSession s = req.getSession(true);
            s.setMaxInactiveInterval(30 * 60);
            String wsToken = token();
            s.setAttribute("userRole", role);
            s.setAttribute("userId", id);
            s.setAttribute("userName", name);
            s.setAttribute("csrf", token());
            s.setAttribute("wsToken", wsToken);
            AlertEndpoint.registerToken(wsToken, role, id);

            resp.sendRedirect(req.getContextPath() + home(role));
        } catch (SQLException ex) {
            log("Login failed", ex);
            req.setAttribute("error", "The service is unavailable. Please try again.");
            req.getRequestDispatcher(VIEW).forward(req, resp);
        }
    }

    private static String home(String role) {
        return "ADMIN".equals(role) ? "/admin/dashboard" : "/responder/dashboard";
    }

    private static String token() {
        byte[] b = new byte[24];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
