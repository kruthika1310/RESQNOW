package controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** One-time messages ("Responder saved.") that survive a redirect. */
final class Flash {
    private Flash() { }

    static void set(HttpServletRequest req, String type, String message) {
        HttpSession s = req.getSession();
        s.setAttribute("flashType", type);
        s.setAttribute("flashMsg", message);
    }

    /** Moves the message from the session to the request so the JSP shows it once. */
    static void move(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s == null) return;
        Object msg = s.getAttribute("flashMsg");
        if (msg != null) {
            req.setAttribute("flashMsg", msg);
            req.setAttribute("flashType", s.getAttribute("flashType"));
            s.removeAttribute("flashMsg");
            s.removeAttribute("flashType");
        }
    }
}
