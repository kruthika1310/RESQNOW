package websocket;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.Gson;

import jakarta.websocket.CloseReason;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;

/**
 * Real-time alerts over WebSocket: ws://host/RESQNOW/ws/alerts?t=TOKEN
 * The token is created at login and proves who is connecting (admin or which responder).
 * Messages are pushed with notifyAdmins(...) and notifyResponder(...).
 */
@ServerEndpoint("/ws/alerts")
public class AlertEndpoint {

    private static final Gson GSON = new Gson();
    private static final Map<String, String[]> TOKENS = new ConcurrentHashMap<>();   // token -> {role, id}
    private static final Set<Session> ADMINS = ConcurrentHashMap.newKeySet();
    private static final Map<Integer, Set<Session>> RESPONDERS = new ConcurrentHashMap<>();

    public static void registerToken(String token, String role, int userId) {
        TOKENS.put(token, new String[] {role, String.valueOf(userId)});
    }

    public static void removeToken(String token) {
        if (token != null) TOKENS.remove(token);
    }

    @OnOpen
    public void onOpen(Session session) throws IOException {
        List<String> t = session.getRequestParameterMap().get("t");
        String[] who = (t == null || t.isEmpty()) ? null : TOKENS.get(t.get(0));
        if (who == null) {
            session.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Not logged in"));
            return;
        }
        if ("ADMIN".equals(who[0])) {
            ADMINS.add(session);
        } else {
            RESPONDERS.computeIfAbsent(Integer.valueOf(who[1]), k -> ConcurrentHashMap.newKeySet()).add(session);
        }
    }

    @OnClose
    public void onClose(Session session) { remove(session); }

    @OnError
    public void onError(Session session, Throwable error) { remove(session); }

    private static void remove(Session session) {
        ADMINS.remove(session);
        for (Set<Session> set : RESPONDERS.values()) set.remove(session);
    }

    /** Push to every logged-in admin. */
    public static void notifyAdmins(String type, String message) {
        send(ADMINS, type, message);
    }

    /** Push to one responder (all of that responder's open browser tabs). */
    public static void notifyResponder(int responderId, String type, String message) {
        Set<Session> set = RESPONDERS.get(responderId);
        if (set != null) send(set, type, message);
    }

    private static void send(Collection<Session> sessions, String type, String message) {
        String json = GSON.toJson(Map.of("type", type, "message", message));
        for (Session s : sessions) {
            if (s.isOpen()) s.getAsyncRemote().sendText(json);
        }
    }
}
