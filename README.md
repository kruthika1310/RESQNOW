# RESQNOW - Emergency Service Management System

Advanced Java project: Servlets, JSP, JDBC, MySQL, Apache Tomcat 10.1, Java WebSocket (MVC).

## Modules
| Module | Login | Main URLs |
|---|---|---|
| Citizen | none | `/` (landing), `/emergency` (request), `/track?ref=...` (status) |
| Admin / Dispatcher | yes | `/admin/dashboard`, `/admin/emergencies`, `/admin/emergency?id=`, `/admin/responders`, `/admin/analytics` |
| Responder | yes | `/responder/dashboard` |
| Real-time | token | `ws://host/RESQNOW/ws/alerts?t=TOKEN` |

## Setup
1. Run `database/resqnow_schema.sql` in MySQL Workbench (creates the `resqnow` database with sample data).
2. Copy `src/main/resources/db.properties.example` to `db.properties` and enter your MySQL password.
3. Eclipse: File > Import > Maven > Existing Maven Projects. Set facets (Dynamic Web Module 6.0, Java 17) and target runtime Tomcat 10.1. Right-click project > Maven > Update Project.
4. Run `util/SetupCheck.java` as a Java Application. Expect row counts and `Admin password check: true`.
5. Right-click project > Run As > Run on Server > Tomcat 10.1. Open http://localhost:8080/RESQNOW/

## Demo logins (sample data only)
- Admin: `admin@resqnow.com` / `admin123`
- Responders: `suresh@`, `divya@`, `kiran@`, `farah@`, `arjun@resqnow.com` / `responder123`

## Project layout
```
src/main/java
  controller/  EmergencyServlet, TrackServlet, LoginServlet, LogoutServlet, AdminServlet, ResponderServlet, Flash
  dao/         EmergencyDAO, AdminDAO, ResponderDAO, Mapper
  model/       Emergency, StatusHistory, Admin, Responder, Notice
  filter/      AuthenticationFilter  (roles + CSRF + no-cache)
  websocket/   AlertEndpoint, WsSessionListener
  util/        DBConnection, PasswordUtil (PBKDF2), SetupCheck
src/main/webapp
  index.jsp, css/, js/, WEB-INF/web.xml
  WEB-INF/views/ citizen/, admin/, responder/, login.jsp, error.jsp
database/resqnow_schema.sql
docs/TESTING.md
```
