<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Responders"/>
<%@ include file="/WEB-INF/views/_staffhead.jspf" %>
<div class="d-flex justify-content-between align-items-center mb-3"><h1 class="h3 fw-bold mb-0">Responders</h1>
  <a class="btn btn-danger" href="${ctx}/admin/responders?edit=new">+ Add responder</a></div>
<c:if test="${not empty editing}">
<form class="card p-3 mb-3" method="post" action="${ctx}/admin/responders/save">
  <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrf}'/>"><input type="hidden" name="id" value="${editing.id}">
  <h2 class="h6 fw-semibold">${editing.id == 0 ? 'Add responder' : 'Edit responder'}</h2>
  <div class="row g-3">
    <div class="col-md-4"><label class="form-label" for="fullName">Name</label><input class="form-control" id="fullName" name="fullName" required maxlength="100" value="<c:out value='${editing.fullName}'/>"></div>
    <div class="col-md-4"><label class="form-label" for="email">Email (login)</label><input class="form-control" id="email" name="email" type="email" required value="<c:out value='${editing.email}'/>"></div>
    <div class="col-md-4"><label class="form-label" for="phone">Phone</label><input class="form-control" id="phone" name="phone" required value="<c:out value='${editing.phone}'/>"></div>
    <div class="col-md-3"><label class="form-label" for="type">Type</label><select class="form-select" id="type" name="type">
      <option ${editing.type == 'Ambulance' ? 'selected' : ''}>Ambulance</option><option ${editing.type == 'Fire' ? 'selected' : ''}>Fire</option>
      <option ${editing.type == 'Police' ? 'selected' : ''}>Police</option><option ${editing.type == 'Disaster' ? 'selected' : ''}>Disaster</option>
      <option ${editing.type == 'General' ? 'selected' : ''}>General</option></select></div>
    <div class="col-md-3"><label class="form-label" for="vehicleNo">Vehicle number</label><input class="form-control" id="vehicleNo" name="vehicleNo" maxlength="30" value="<c:out value='${editing.vehicleNo}'/>"></div>
    <div class="col-md-3"><label class="form-label" for="availability">Availability</label><select class="form-select" id="availability" name="availability">
      <option ${editing.availability != 'Offline' ? 'selected' : ''}>Available</option><option ${editing.availability == 'Offline' ? 'selected' : ''}>Offline</option></select>
      <c:if test="${editing.availability == 'Busy'}"><div class="form-text">Currently busy on an assignment.</div></c:if></div>
    <div class="col-md-3"><label class="form-label" for="password">Password ${editing.id == 0 ? '' : '(leave empty to keep)'}</label><input class="form-control" id="password" name="password" type="password" minlength="6" autocomplete="new-password" ${editing.id == 0 ? 'required' : ''}></div>
  </div>
  <div class="mt-3"><button class="btn btn-dark">Save</button> <a class="btn btn-outline-secondary" href="${ctx}/admin/responders">Cancel</a></div>
</form>
</c:if>
<div class="card p-2"><div class="table-responsive"><table class="table table-hover mb-0">
  <thead><tr><th>Name</th><th>Type</th><th>Vehicle</th><th>Phone</th><th>Availability</th><th>Assignments</th><th></th></tr></thead>
  <tbody>
  <c:forEach var="r" items="${responders}">
    <tr><td><c:out value="${r.fullName}"/><br><span class="small text-secondary"><c:out value="${r.email}"/></span></td><td>${r.type}</td><td><c:out value="${r.vehicleNo}"/></td><td><c:out value="${r.phone}"/></td>
    <td><span class="badge ${r.availability == 'Available' ? 'text-bg-success' : r.availability == 'Busy' ? 'text-bg-danger' : 'text-bg-secondary'}">${r.availability}</span></td>
    <td>${r.totalAssignments} total, ${r.activeAssignments} active</td>
    <td><a class="btn btn-sm btn-outline-dark" href="${ctx}/admin/responders?edit=${r.id}">Edit</a></td></tr>
  </c:forEach>
  </tbody></table></div></div>
<%@ include file="/WEB-INF/views/_stafffoot.jspf" %>
</body>
</html>
