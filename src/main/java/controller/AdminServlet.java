package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import dao.AdminDAO;
import dao.EmergencyDAO;
import dao.ResponderDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Emergency;
import model.Responder;
import util.PasswordUtil;
import websocket.AlertEndpoint;

/** Dispatcher console. All URLs under /admin/* (protected by AuthenticationFilter). */
@WebServlet("/admin/*")
public class AdminServlet extends HttpServlet {

    private static final String V = "/WEB-INF/views/admin/";
    private static final List<String> PRIORITIES = List.of("Low", "Medium", "High", "Critical");
    private static final List<String> TYPES = List.of("Ambulance", "Fire", "Police", "Disaster", "General");
    private static final Map<String, String> CATEGORY_TYPE = Map.of(
            "Medical", "Ambulance", "Road Accident", "Ambulance", "Fire", "Fire",
            "Police", "Police", "Disaster", "Disaster", "Other", "General");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{10,13}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final AdminDAO adminDAO = new AdminDAO();
    private final ResponderDAO responderDAO = new ResponderDAO();
    private final EmergencyDAO emergencyDAO = new EmergencyDAO();

    // ===================== GET: show pages =====================
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        Flash.move(req);
        try {
            switch (path(req)) {
                case "/dashboard":
                    req.setAttribute("stats", adminDAO.stats());
                    req.setAttribute("categories", adminDAO.categoryCounts());
                    req.setAttribute("recent", adminDAO.recent(6));
                    req.setAttribute("notices", adminDAO.notices(8));
                    req.setAttribute("avgResponse", adminDAO.averageResponseMinutes());
                    forward(req, resp, "dashboard.jsp");
                    return;
                case "/emergencies": {
                    String q = clean(req.getParameter("q"));
                    String status = clean(req.getParameter("status"));
                    String priority = clean(req.getParameter("priority"));
                    req.setAttribute("emergencies", adminDAO.search(q, status, priority));
                    req.setAttribute("fq", q == null ? "" : q);
                    req.setAttribute("fstatus", status == null ? "" : status);
                    req.setAttribute("fpriority", priority == null ? "" : priority);
                    forward(req, resp, "emergencies.jsp");
                    return;
                }
                case "/emergency": {
                    int id = toInt(req.getParameter("id"), -1);
                    Emergency e = adminDAO.findEmergency(id);
                    if (e == null) { resp.sendError(HttpServletResponse.SC_NOT_FOUND); return; }
                    String preferred = CATEGORY_TYPE.get(e.getCategory());
                    req.setAttribute("em", e);
                    req.setAttribute("history", emergencyDAO.findHistory(id));
                    req.setAttribute("responders", responderDAO.findAvailable(preferred));
                    req.setAttribute("preferredType", preferred);
                    forward(req, resp, "emergency-detail.jsp");
                    return;
                }
                case "/responders": {
                    req.setAttribute("responders", responderDAO.findAll());
                    String edit = req.getParameter("edit");
                    if ("new".equals(edit)) {
                        Responder r = new Responder();
                        r.setType("Ambulance");
                        r.setAvailability("Available");
                        req.setAttribute("editing", r);
                    } else if (edit != null) {
                        Responder r = responderDAO.findById(toInt(edit, -1));
                        if (r != null) req.setAttribute("editing", r);
                    }
                    forward(req, resp, "responders.jsp");
                    return;
                }
                case "/analytics":
                    req.setAttribute("stats", adminDAO.stats());
                    req.setAttribute("categories", adminDAO.categoryCounts());
                    req.setAttribute("avgResponse", adminDAO.averageResponseMinutes());
                    forward(req, resp, "analytics.jsp");
                    return;
                default:
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException ex) {
            throw new ServletException("Database error", ex);
        }
    }

    // ===================== POST: change data =====================
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        int adminId = (Integer) req.getSession().getAttribute("userId");
        try {
            switch (path(req)) {
                case "/emergency/priority": {
                    int id = toInt(req.getParameter("id"), -1);
                    String priority = req.getParameter("priority");
                    if (PRIORITIES.contains(priority)) {
                        adminDAO.updatePriority(id, priority);
                        Flash.set(req, "success", "Priority set to " + priority + ".");
                    } else {
                        Flash.set(req, "error", "Invalid priority.");
                    }
                    redirect(req, resp, "/admin/emergency?id=" + id);
                    return;
                }
                case "/emergency/assign": {
                    int id = toInt(req.getParameter("id"), -1);
                    int responderId = toInt(req.getParameter("responderId"), -1);
                    try {
                        adminDAO.assign(id, responderId, adminId);
                        Emergency e = adminDAO.findEmergency(id);
                        AlertEndpoint.notifyResponder(responderId, "alert",
                                "New assignment: " + e.getReferenceNo() + " (" + e.getCategory() + ")");
                        AlertEndpoint.notifyAdmins("update", e.getReferenceNo() + " assigned to " + e.getResponderName());
                        Flash.set(req, "success", "Responder assigned.");
                    } catch (IllegalArgumentException ex) {
                        Flash.set(req, "error", ex.getMessage());
                    }
                    redirect(req, resp, "/admin/emergency?id=" + id);
                    return;
                }
                case "/emergency/status": {
                    int id = toInt(req.getParameter("id"), -1);
                    try {
                        adminDAO.updateStatus(id, req.getParameter("status"), adminId);
                        AlertEndpoint.notifyAdmins("update", "An emergency status was updated");
                        Flash.set(req, "success", "Status updated.");
                    } catch (IllegalArgumentException ex) {
                        Flash.set(req, "error", ex.getMessage());
                    }
                    redirect(req, resp, "/admin/emergency?id=" + id);
                    return;
                }
                case "/responders/save":
                    saveResponder(req, resp);
                    return;
                case "/notifications/read":
                    adminDAO.markNoticesRead();
                    redirect(req, resp, "/admin/dashboard");
                    return;
                default:
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException ex) {
            throw new ServletException("Database error", ex);
        }
    }

    private void saveResponder(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, IOException {
        int id = toInt(req.getParameter("id"), 0);
        Responder r = new Responder();
        r.setId(id);
        r.setFullName(clean(req.getParameter("fullName")));
        String email = clean(req.getParameter("email"));
        r.setEmail(email == null ? null : email.toLowerCase());
        String phone = clean(req.getParameter("phone"));
        r.setPhone(phone == null ? null : phone.replaceAll("[ -]", ""));
        r.setType(req.getParameter("type"));
        r.setVehicleNo(clean(req.getParameter("vehicleNo")));
        r.setAvailability(req.getParameter("availability"));
        String password = req.getParameter("password");
        if (password != null && password.isEmpty()) password = null;

        String error = null;
        if (r.getFullName() == null || r.getFullName().length() > 100) {
            error = "Enter the responder name (up to 100 characters).";
        } else if (r.getEmail() == null || !EMAIL.matcher(r.getEmail()).matches()) {
            error = "Enter a valid email address.";
        } else if (r.getPhone() == null || !PHONE.matcher(r.getPhone()).matches()) {
            error = "Phone number must be 10 to 13 digits.";
        } else if (!TYPES.contains(r.getType())) {
            error = "Choose a responder type.";
        } else if (!"Available".equals(r.getAvailability()) && !"Offline".equals(r.getAvailability())) {
            error = "Availability must be Available or Offline.";
        } else if (id == 0 && (password == null || password.length() < 6)) {
            error = "Set a password of at least 6 characters.";
        } else if (password != null && password.length() < 6) {
            error = "Password must be at least 6 characters.";
        }
        String back = "/admin/responders?edit=" + (id == 0 ? "new" : String.valueOf(id));
        if (error != null) {
            Flash.set(req, "error", error);
            redirect(req, resp, back);
            return;
        }
        try {
            responderDAO.save(r, password == null ? null : PasswordUtil.hash(password));
            Flash.set(req, "success", "Responder saved.");
            redirect(req, resp, "/admin/responders");
        } catch (SQLIntegrityConstraintViolationException duplicate) {
            Flash.set(req, "error", "That email is already used by another responder.");
            redirect(req, resp, back);
        }
    }

    // ===================== helpers =====================
    private static String path(HttpServletRequest req) {
        String p = req.getPathInfo();
        return (p == null || "/".equals(p)) ? "/dashboard" : p;
    }

    private void forward(HttpServletRequest req, HttpServletResponse resp, String page)
            throws ServletException, IOException {
        req.getRequestDispatcher(V + page).forward(req, resp);
    }

    private void redirect(HttpServletRequest req, HttpServletResponse resp, String url) throws IOException {
        resp.sendRedirect(req.getContextPath() + url);
    }

    private static String clean(String s) {
        if (s == null) return null;
        s = s.trim();
        return s.isEmpty() ? null : s;
    }

    private static int toInt(String s, int fallback) {
        try { return Integer.parseInt(s); } catch (NumberFormatException | NullPointerException e) { return fallback; }
    }
}
