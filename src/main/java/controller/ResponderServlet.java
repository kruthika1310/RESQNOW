package controller;

import java.io.IOException;
import java.sql.SQLException;

import dao.ResponderDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Responder;
import websocket.AlertEndpoint;

/** Responder dashboard. All URLs under /responder/* (protected by AuthenticationFilter). */
@WebServlet("/responder/*")
public class ResponderServlet extends HttpServlet {

    private final ResponderDAO dao = new ResponderDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (!"/dashboard".equals(path(req))) { resp.sendError(HttpServletResponse.SC_NOT_FOUND); return; }
        Flash.move(req);
        int id = userId(req);
        try {
            Responder me = dao.findById(id);
            if (me == null) {   // account removed while logged in
                req.getSession().invalidate();
                resp.sendRedirect(req.getContextPath() + "/login");
                return;
            }
            req.setAttribute("me", me);
            req.setAttribute("assignments", dao.assignmentsFor(id));
            req.setAttribute("counts", dao.counts(id));
            req.setAttribute("notices", dao.notices(id, 6));
            req.getRequestDispatcher("/WEB-INF/views/responder/dashboard.jsp").forward(req, resp);
        } catch (SQLException ex) {
            throw new ServletException("Database error", ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        int id = userId(req);
        try {
            switch (path(req)) {
                case "/status":
                    try {
                        int emergencyId = Integer.parseInt(req.getParameter("emergencyId"));
                        String[] result = dao.advance(id, emergencyId);   // {newStatus, reference}
                        AlertEndpoint.notifyAdmins("alert", result[1] + " is now " + result[0]);
                        Flash.set(req, "success", "Status updated to " + result[0] + ".");
                    } catch (NumberFormatException | NullPointerException ex) {
                        Flash.set(req, "error", "Invalid request.");
                    } catch (IllegalArgumentException ex) {
                        Flash.set(req, "error", ex.getMessage());
                    }
                    break;
                case "/availability":
                    try {
                        dao.setAvailability(id, req.getParameter("availability"));
                        Flash.set(req, "success", "Availability updated.");
                    } catch (IllegalArgumentException ex) {
                        Flash.set(req, "error", ex.getMessage());
                    }
                    break;
                case "/notifications/read":
                    dao.markNoticesRead(id);
                    break;
                default:
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
            }
        } catch (SQLException ex) {
            throw new ServletException("Database error", ex);
        }
        resp.sendRedirect(req.getContextPath() + "/responder/dashboard");
    }

    private static String path(HttpServletRequest req) {
        String p = req.getPathInfo();
        return (p == null || "/".equals(p)) ? "/dashboard" : p;
    }

    private static int userId(HttpServletRequest req) {
        return (Integer) req.getSession().getAttribute("userId");
    }
}
