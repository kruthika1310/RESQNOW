<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Emergency details"/><c:set var="useMap" value="${em.latitude != null}"/>
<%@ include file="/WEB-INF/views/_staffhead.jspf" %>
<a href="${ctx}/admin/emergencies" class="btn btn-sm btn-outline-secondary mb-3">&larr; All emergencies</a>
<div class="row g-3">
  <div class="col-lg-7">
    <div class="card p-3 mb-3">
      <h1 class="h4 fw-bold"><c:out value="${em.referenceNo}"/> &middot; <c:out value="${em.category}"/></h1>
      <div class="row g-2 mb-2">
        <div class="col-6 col-md-3"><span class="small text-secondary">Status</span><br><strong>${em.status}</strong></div>
        <div class="col-6 col-md-3"><span class="small text-secondary">Priority</span><br><strong>${em.priority}</strong></div>
        <div class="col-6 col-md-3"><span class="small text-secondary">Received</span><br><fmt:formatDate value="${em.createdAt}" pattern="dd MMM, hh:mm a"/></div>
        <div class="col-6 col-md-3"><span class="small text-secondary">Responder</span><br><c:out value="${empty em.responderName ? 'Not assigned' : em.responderName}"/></div>
      </div>
      <p class="mb-1"><span class="small text-secondary">Contact</span><br>
        <c:choose><c:when test="${not empty em.phone}"><a href="tel:<c:out value='${em.phone}'/>"><c:out value="${em.phone}"/></a></c:when><c:otherwise>Not provided</c:otherwise></c:choose></p>
      <p class="mb-1"><span class="small text-secondary">Description</span><br><c:out value="${empty em.description ? 'No description' : em.description}"/></p>
      <p class="mb-0"><span class="small text-secondary">Location (<c:out value="${em.locationSource}"/>)</span><br>
        <c:out value="${empty em.locationAddress ? 'No address given' : em.locationAddress}"/>
        <c:if test="${em.latitude != null}"> &middot; ${em.latitude}, ${em.longitude}</c:if></p>
    </div>
    <c:choose>
      <c:when test="${em.latitude != null}"><div id="map"></div></c:when>
      <c:otherwise><div class="notice">The citizen did not share a location. Use the address or description, or call the contact number.</div></c:otherwise>
    </c:choose>
  </div>
  <div class="col-lg-5">
    <form class="card p-3 mb-3" method="post" action="${ctx}/admin/emergency/priority">
      <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrf}'/>"><input type="hidden" name="id" value="${em.id}">
      <label class="form-label fw-semibold" for="priority">Set priority</label>
      <div class="d-flex gap-2"><select class="form-select" id="priority" name="priority">
        <option ${em.priority == 'Low' ? 'selected' : ''}>Low</option><option ${em.priority == 'Medium' ? 'selected' : ''}>Medium</option>
        <option ${em.priority == 'High' ? 'selected' : ''}>High</option><option ${em.priority == 'Critical' ? 'selected' : ''}>Critical</option></select>
        <button class="btn btn-dark">Save</button></div>
    </form>
    <c:if test="${em.status == 'Pending' or em.status == 'Assigned'}">
    <form class="card p-3 mb-3" method="post" action="${ctx}/admin/emergency/assign">
      <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrf}'/>"><input type="hidden" name="id" value="${em.id}">
      <label class="form-label fw-semibold" for="responderId">Assign a responder <span class="small text-secondary">(best match: <c:out value="${preferredType}"/>)</span></label>
      <c:choose>
        <c:when test="${empty responders}"><div class="text-secondary">No responders are available right now.</div></c:when>
        <c:otherwise><div class="d-flex gap-2"><select class="form-select" id="responderId" name="responderId">
          <c:forEach var="r" items="${responders}"><option value="${r.id}"><c:out value="${r.fullName}"/> &ndash; ${r.type}${r.type == preferredType ? ' (best match)' : ''}</option></c:forEach></select>
          <button class="btn btn-danger">${em.status == 'Assigned' ? 'Reassign' : 'Assign'}</button></div></c:otherwise>
      </c:choose>
    </form>
    </c:if>
    <form class="card p-3 mb-3" method="post" action="${ctx}/admin/emergency/status">
      <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrf}'/>"><input type="hidden" name="id" value="${em.id}">
      <label class="form-label fw-semibold" for="status">Update status</label>
      <div class="d-flex gap-2"><select class="form-select" id="status" name="status"><option>Pending</option><option>Resolved</option><option>Cancelled</option></select>
      <button class="btn btn-outline-dark">Update</button></div>
      <div class="form-text">Accepted, On the Way and Arrived are updated by the responder.</div>
    </form>
    <div class="card p-3"><h2 class="h6 fw-semibold">History</h2>
      <c:forEach var="h" items="${history}"><div class="py-1 border-bottom"><strong>${h.status}</strong> <span class="small text-secondary"><fmt:formatDate value="${h.changedAt}" pattern="dd MMM, hh:mm a"/></span></div></c:forEach></div>
  </div>
</div>
<%@ include file="/WEB-INF/views/_stafffoot.jspf" %>
<c:if test="${em.latitude != null}">
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script>
  var map = L.map('map').setView([${em.latitude}, ${em.longitude}], 16);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {maxZoom: 19, attribution: '&copy; OpenStreetMap contributors'}).addTo(map);
  L.marker([${em.latitude}, ${em.longitude}]).addTo(map);
</script>
</c:if>
</body>
</html>
