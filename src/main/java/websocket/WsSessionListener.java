package websocket;

import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

/** When a login session ends (logout or timeout) its WebSocket token stops working. */
@WebListener
public class WsSessionListener implements HttpSessionListener {
    @Override
    public void sessionDestroyed(HttpSessionEvent event) {
        Object token = event.getSession().getAttribute("wsToken");
        AlertEndpoint.removeToken(token == null ? null : token.toString());
    }
}
