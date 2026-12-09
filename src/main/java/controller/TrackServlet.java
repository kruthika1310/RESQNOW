package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.google.gson.Gson;

import dao.EmergencyDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Emergency;

/** Public tracking by reference ID. Shows status only, never phone or location. */
@WebServlet("/track")
public class TrackServlet extends HttpServlet {

    private static final Pattern REF = Pattern.compile("^RQN-[0-9]{8}-[A-Z0-9]{4,8}$");
    private static final List<String> STEPS =
            List.of("Pending", "Assigned", "Accepted", "On the Way", "Arrived", "Resolved");
    private static final String PAGE = "/WEB-INF/views/citizen/track.jsp";

    private final EmergencyDAO dao = new EmergencyDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String ref = req.getParameter("ref");
        boolean json = "json".equals(req.getParameter("format"));

        if (ref == null || ref.isBlank()) {
            req.getRequestDispatcher(PAGE).forward(req, resp);
            return;
        }
        ref = ref.trim().toUpperCase();

        try {
            Emergency em = REF.matcher(ref).matches() ? dao.findByReference(ref) : null;

            if (json) {   // used by the tracking page to check for status changes
                resp.setContentType("application/json");
                resp.setCharacterEncoding("UTF-8");
                if (em == null) {
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    resp.getWriter().write("{\"error\":\"not found\"}");
                } else {
                    resp.getWriter().write(new Gson().toJson(Map.of("status", em.getStatus())));
                }
                return;
            }

            if (em == null) {
                req.setAttribute("error", "No request found for that reference ID. Check it and try again.");
            } else {
                int index = STEPS.indexOf(em.getStatus());
                if ("Resolved".equals(em.getStatus())) index = STEPS.size();   // every step done
                req.setAttribute("em", em);
                req.setAttribute("history", dao.findHistory(em.getId()));
                req.setAttribute("steps", STEPS);
                req.setAttribute("stepIndex", index);
                req.setAttribute("justSubmitted", "1".equals(req.getParameter("new")));
            }
        } catch (SQLException ex) {
            log("Tracking lookup failed", ex);
            if (json) {
                resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                return;
            }
            req.setAttribute("error", "Something went wrong. Please try again in a moment.");
        }
        req.getRequestDispatcher(PAGE).forward(req, resp);
    }
}
