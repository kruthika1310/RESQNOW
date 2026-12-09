<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Dashboard"/><c:set var="live" value="${true}"/>
<%@ include file="/WEB-INF/views/_staffhead.jspf" %>
<h1 class="h3 fw-bold mb-3">Dashboard</h1>
<div class="row g-3 mb-4">
  <div class="col-6 col-lg"><div class="card stat-card p-3"><span class="small text-secondary">Total emergencies</span><span class="num">${stats.total}</span></div></div>
  <div class="col-6 col-lg"><div class="card stat-card p-3"><span class="small text-secondary">Pending</span><span class="num text-danger">${stats.pending}</span></div></div>
  <div class="col-6 col-lg"><div class="card stat-card p-3"><span class="small text-secondary">Active</span><span class="num">${stats.active}</span></div></div>
  <div class="col-6 col-lg"><div class="card stat-card p-3"><span class="small text-secondary">Completed</span><span class="num">${stats.completed}</span></div></div>
  <div class="col-12 col-lg"><div class="card stat-card p-3"><span class="small text-secondary">Responders available</span><span class="num">${stats.available}</span></div></div>
</div>
<div class="row g-3 mb-3">
  <div class="col-lg-6"><div class="card p-3 h-100"><h2 class="h6 fw-semibold">Emergencies by category</h2>
    <c:forEach var="c" items="${categories}">
      <div class="d-flex align-items-center gap-2 my-2">
        <span style="width:110px" class="small"><c:out value="${c.key}"/></span>
        <div class="bar-track flex-grow-1"><div class="bar-fill" style="width:${stats.total > 0 ? c.value * 100 / stats.total : 0}%"></div></div>
        <strong>${c.value}</strong>
      </div>
    </c:forEach>
    <p class="small text-secondary mt-2 mb-0">Average time to arrival:
      <c:choose><c:when test="${not empty avgResponse}"><strong><fmt:formatNumber value="${avgResponse}" maxFractionDigits="1"/> min</strong></c:when><c:otherwise>no data yet</c:otherwise></c:choose></p>
  </div></div>
  <div class="col-lg-6"><div class="card p-3 h-100"><div class="d-flex justify-content-between align-items-center"><h2 class="h6 fw-semibold mb-0">Notifications</h2>
    <form method="post" action="${ctx}/admin/notifications/read"><input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrf}'/>"><button class="btn btn-sm btn-outline-secondary">Mark all read</button></form></div>
    <c:forEach var="n" items="${notices}">
      <div class="py-2 border-bottom ${n.read ? '' : 'notice-unread'}"><c:out value="${n.message}"/><br><span class="small text-secondary"><fmt:formatDate value="${n.createdAt}" pattern="dd MMM, hh:mm a"/></span></div>
    </c:forEach>
    <c:if test="${empty notices}"><p class="text-secondary mt-3 mb-0">No notifications.</p></c:if>
  </div></div>
</div>
<div class="card p-3"><div class="d-flex justify-content-between"><h2 class="h6 fw-semibold">Recent emergency requests</h2><a href="${ctx}/admin/emergencies">View all</a></div>
  <div class="table-responsive"><table class="table table-sm mb-0">
    <thead><tr><th>ID</th><th>Category</th><th>Priority</th><th>Status</th><th>Responder</th><th>Received</th></tr></thead>
    <tbody>
    <c:forEach var="e" items="${recent}">
      <tr><td><a href="${ctx}/admin/emergency?id=${e.id}"><c:out value="${e.referenceNo}"/></a></td><td><c:out value="${e.category}"/></td>
      <td><span class="badge ${e.priority == 'Critical' ? 'text-bg-danger' : e.priority == 'High' ? 'text-bg-warning' : e.priority == 'Medium' ? 'text-bg-primary' : 'text-bg-secondary'}">${e.priority}</span></td>
      <td>${e.status}</td><td><c:out value="${empty e.responderName ? '—' : e.responderName}"/></td><td><fmt:formatDate value="${e.createdAt}" pattern="dd MMM, hh:mm a"/></td></tr>
    </c:forEach>
    </tbody></table></div></div>
<%@ include file="/WEB-INF/views/_stafffoot.jspf" %>
</body>
</html>
