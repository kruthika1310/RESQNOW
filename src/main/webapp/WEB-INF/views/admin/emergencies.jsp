<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Emergencies"/><c:set var="live" value="${true}"/>
<%@ include file="/WEB-INF/views/_staffhead.jspf" %>
<h1 class="h3 fw-bold mb-3">Emergency requests</h1>
<form class="card p-3 mb-3" method="get" action="${ctx}/admin/emergencies">
  <div class="row g-2">
    <div class="col-md-5"><input class="form-control" name="q" value="<c:out value='${fq}'/>" placeholder="Search ID, description, address, phone" aria-label="Search"></div>
    <div class="col-md-3"><select class="form-select" name="status" aria-label="Status">
      <option value="">All statuses</option>
      <option ${fstatus == 'Pending' ? 'selected' : ''}>Pending</option><option ${fstatus == 'Assigned' ? 'selected' : ''}>Assigned</option>
      <option ${fstatus == 'Accepted' ? 'selected' : ''}>Accepted</option><option ${fstatus == 'On the Way' ? 'selected' : ''}>On the Way</option>
      <option ${fstatus == 'Arrived' ? 'selected' : ''}>Arrived</option><option ${fstatus == 'Resolved' ? 'selected' : ''}>Resolved</option>
      <option ${fstatus == 'Cancelled' ? 'selected' : ''}>Cancelled</option></select></div>
    <div class="col-md-2"><select class="form-select" name="priority" aria-label="Priority">
      <option value="">All priorities</option>
      <option ${fpriority == 'Critical' ? 'selected' : ''}>Critical</option><option ${fpriority == 'High' ? 'selected' : ''}>High</option>
      <option ${fpriority == 'Medium' ? 'selected' : ''}>Medium</option><option ${fpriority == 'Low' ? 'selected' : ''}>Low</option></select></div>
    <div class="col-md-2 d-grid"><button class="btn btn-dark">Filter</button></div>
  </div>
</form>
<div class="card p-2"><div class="table-responsive"><table class="table table-hover mb-0">
  <thead><tr><th>ID</th><th>Category</th><th>Location</th><th>Contact</th><th>Description</th><th>Priority</th><th>Time</th><th>Status</th><th>Responder</th><th></th></tr></thead>
  <tbody>
  <c:forEach var="e" items="${emergencies}">
    <tr>
      <td><c:out value="${e.referenceNo}"/></td><td><c:out value="${e.category}"/></td>
      <td><c:if test="${e.latitude != null}"><fmt:formatNumber value="${e.latitude}" maxFractionDigits="4"/>, <fmt:formatNumber value="${e.longitude}" maxFractionDigits="4"/><br></c:if>
          <small><c:out value="${empty e.locationAddress ? (e.latitude == null ? 'Not available' : '') : e.locationAddress}"/></small></td>
      <td><c:out value="${empty e.phone ? '—' : e.phone}"/></td>
      <td class="desc-cell"><c:out value="${empty e.description ? '—' : e.description}"/></td>
      <td><span class="badge ${e.priority == 'Critical' ? 'text-bg-danger' : e.priority == 'High' ? 'text-bg-warning' : e.priority == 'Medium' ? 'text-bg-primary' : 'text-bg-secondary'}">${e.priority}</span></td>
      <td><fmt:formatDate value="${e.createdAt}" pattern="dd MMM, hh:mm a"/></td><td>${e.status}</td>
      <td><c:out value="${empty e.responderName ? '—' : e.responderName}"/></td>
      <td><a class="btn btn-sm btn-dark" href="${ctx}/admin/emergency?id=${e.id}">Open</a></td>
    </tr>
  </c:forEach>
  <c:if test="${empty emergencies}"><tr><td colspan="10" class="text-center text-secondary py-4">No emergencies match.</td></tr></c:if>
  </tbody></table></div></div>
<%@ include file="/WEB-INF/views/_stafffoot.jspf" %>
</body>
</html>
