package controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.regex.Pattern;

import dao.EmergencyDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Emergency;
import websocket.AlertEndpoint;
import util.PriorityCalculator;

/** Citizen emergency form. GET shows the form, POST saves the request. No login needed. */
@WebServlet("/emergency")
public class EmergencyServlet extends HttpServlet {

    private static final List<String> CATEGORIES =
            List.of("Medical", "Fire", "Road Accident", "Police", "Disaster", "Other");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{10,13}$");
    private static final String FORM = "/WEB-INF/views/citizen/emergency.jsp";

    private final EmergencyDAO dao = new EmergencyDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        String type = req.getParameter("type");
        if (type != null && CATEGORIES.contains(type)) req.setAttribute("selected", type);
        req.getRequestDispatcher(FORM).forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        String category = trim(req.getParameter("category"));
        String description = trim(req.getParameter("description"));
        String phone = trim(req.getParameter("phone"));
        String address = trim(req.getParameter("address"));
        String latText = trim(req.getParameter("lat"));
        String lngText = trim(req.getParameter("lng"));
        String source = trim(req.getParameter("locSource"));

        // Give the typed values back to the form if something is wrong
        req.setAttribute("selected", category);
        req.setAttribute("description", description);
        req.setAttribute("phone", phone);
        req.setAttribute("address", address);
        req.setAttribute("lat", latText);
        req.setAttribute("lng", lngText);
        req.setAttribute("locSource", source);

        // ---- validation (phone and location are optional) ----
        if (category == null || !CATEGORIES.contains(category)) {
            fail(req, resp, "Please choose the type of emergency.");
            return;
        }
        if (description != null && description.length() > 500) {
            fail(req, resp, "Description can be at most 500 characters.");
            return;
        }
        if (address != null && address.length() > 255) {
            fail(req, resp, "Address can be at most 255 characters.");
            return;
        }
        if (phone != null) {
            phone = phone.replaceAll("[ -]", "");
            if (!PHONE.matcher(phone).matches()) {
                fail(req, resp, "Callback number must be 10 to 13 digits. You can also leave it empty.");
                return;
            }
        }
        Double lat = null, lng = null;
        String locationSource = "UNKNOWN";
        if (latText != null && lngText != null) {
            try {
                lat = Double.valueOf(latText);
                lng = Double.valueOf(lngText);
            } catch (NumberFormatException ex) {
                fail(req, resp, "The location is not valid. Mark it on the map again.");
                return;
            }
            if (lat < -90 || lat > 90 || lng < -180 || lng > 180) {
                fail(req, resp, "The location is out of range. Mark it on the map again.");
                return;
            }
            locationSource = "GPS".equals(source) ? "GPS" : "MANUAL";
        }

        Emergency e = new Emergency();
        e.setCategory(category);
        e.setDescription(description);
        e.setPhone(phone);
        e.setLatitude(lat);
        e.setLongitude(lng);
        e.setLocationAddress(address);
        e.setLocationSource(locationSource);
        // Automatically calculate emergency priority
String suggestedPriority =
        PriorityCalculator.calculatePriority(category, description);

e.setPriority(suggestedPriority);

        try {
            String ref = dao.create(e);
            AlertEndpoint.notifyAdmins("alert", "New " + category + " emergency " + ref);
            // Redirect after POST: refreshing the page cannot send the request twice
            resp.sendRedirect(req.getContextPath() + "/track?new=1&ref=" + ref);
        } catch (SQLException ex) {
            log("Could not save emergency", ex);
            fail(req, resp, "We could not save your request. Please try again, or call 112 now.");
        }
    }

    private void fail(HttpServletRequest req, HttpServletResponse resp, String message)
            throws ServletException, IOException {
        req.setAttribute("error", message);
        req.getRequestDispatcher(FORM).forward(req, resp);
    }

    /** Trims text and turns empty text into null. */
    private static String trim(String s) {
        if (s == null) return null;
        s = s.trim();
        return s.isEmpty() ? null : s;
    }
}
