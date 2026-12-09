<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Staff login"/>
<%@ include file="/WEB-INF/views/citizen/_head.jspf" %>
<main class="container py-5" style="max-width:460px">
  <h1 class="h3 fw-bold">Staff login</h1>
  <p class="text-secondary">For administrators and emergency responders. Citizens do not need an account.</p>
  <c:if test="${loggedOut}"><div class="alert alert-success">You have been logged out.</div></c:if>
  <c:if test="${not empty error}"><div class="alert alert-danger" role="alert"><c:out value="${error}"/></div></c:if>
  <form method="post" action="${ctx}/login" class="border rounded-4 p-4">
    <div class="mb-3">
      <label class="form-label fw-semibold" for="role">I am a</label>
      <select class="form-select" id="role" name="role">
        <option value="admin" ${role != 'RESPONDER' ? 'selected' : ''}>Admin / Dispatcher</option>
        <option value="responder" ${role == 'RESPONDER' ? 'selected' : ''}>Emergency Responder</option>
      </select>
    </div>
    <div class="mb-3">
      <label class="form-label fw-semibold" for="email">Email</label>
      <input class="form-control" id="email" name="email" type="email" required autocomplete="username" value="<c:out value='${email}'/>">
    </div>
    <div class="mb-3">
      <label class="form-label fw-semibold" for="password">Password</label>
      <input class="form-control" id="password" name="password" type="password" required autocomplete="current-password">
    </div>
    <button class="btn btn-danger w-100 py-2 fw-semibold" type="submit">Log in</button>
  </form>
  <div class="notice mt-3"><b>Demo accounts (sample data)</b><br>
    Admin: admin@resqnow.com / admin123<br>
    Responder: suresh@resqnow.com / responder123</div>
</main>
<%@ include file="/WEB-INF/views/citizen/_foot.jspf" %>
</body>
</html>
