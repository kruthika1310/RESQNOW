<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="My assignments"/><c:set var="live" value="${true}"/>
<%@ include file="/WEB-INF/views/_staffhead.jspf" %>
<h1 class="h3 fw-bold mb-3">My assignments</h1>
<div class="row g-3 mb-3">
  <div class="col-4"><div class="card stat-card p-3"><span class="small text-secondary">Total</span><span class="num">${counts.total}</span></div></div>
  <div class="col-4"><div class="card stat-card p-3"><span class="small text-secondary">Active</span><span class="num text-danger">${counts.active}</span></div></div>
  <div class="col-4"><div class="card stat-card p-3"><span class="small text-secondary">Completed</span><span class="num">${counts.done}</span></div></div>
</div>
<div class="row g-3 mb-3">
  <div class="col-lg-6"><div class="card p-3 h-100"><h2 class="h6 fw-semibold">Profile</h2>
    <p class="mb-2"><strong><c:out value="${me.fullName}"/></strong><br><span class="text-secondary small">${me.type} &middot; <c:out value="${me.vehicleNo}"/> &middot; <c:out value="${me.phone}"/><br><c:out value="${me.email}"/></span></p>
    <form method="post" action="${ctx}/responder/availability" class="d-flex gap-2 align-items-center">
      <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrf}'/>">
      <label class="visually-hidden" for="availability">Availability</label>
      <c:choose>
        <c:when test="${me.availability == 'Busy'}"><span class="badge text-bg-danger">Busy</span><span class="small text-secondary">You are busy while an assignment is active.</span></c:when>
        <c:otherwise><select class="form-select w-auto" id="availability" name="availability"><option ${me.availability == 'Available' ? 'selected' : ''}>Available</option><option ${me.availability == 'Offline' ? 'selected' : ''}>Offline</option></select>
          <button class="btn btn-dark btn-sm">Update</button></c:otherwise>
      </c:choose>
    </form></div></div>
  <div class="col-lg-6"><div class="card p-3 h-100"><div class="d-flex justify-content-between align-items-center"><h2 class="h6 fw-semibold mb-0">Notifications</h2>
    <form method="post" action="${ctx}/responder/notifications/read"><input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrf}'/>"><button class="btn btn-sm btn-outline-secondary">Mark all read</button></form></div>
    <c:forEach var="n" items="${notices}"><div class="py-2 border-bottom ${n.read ? '' : 'notice-unread'}"><c:out value="${n.message}"/><br><span class="small text-secondary"><fmt:formatDate value="${n.createdAt}" pattern="dd MMM, hh:mm a"/></span></div></c:forEach>
    <c:if test="${empty notices}"><p class="text-secondary mt-3 mb-0">No new assignments.</p></c:if></div></div>
</div>
<c:forEach var="a" items="${assignments}">
  <c:choose>
    <c:when test="${a.status == 'Assigned'}"><c:set var="nextLabel" value="Accept assignment"/></c:when>
    <c:when test="${a.status == 'Accepted'}"><c:set var="nextLabel" value="Start: on the way"/></c:when>
    <c:when test="${a.status == 'On the Way'}"><c:set var="nextLabel" value="Mark arrived"/></c:when>
    <c:when test="${a.status == 'Arrived'}"><c:set var="nextLabel" value="Mark resolved"/></c:when>
    <c:otherwise><c:set var="nextLabel" value=""/></c:otherwise>
  </c:choose>
  <div class="card p-3 mb-3">
    <div class="d-flex flex-wrap justify-content-between gap-2">
      <h2 class="h6 fw-bold mb-0"><c:out value="${a.referenceNo}"/> &middot; <c:out value="${a.category}"/>
        <span class="badge ${a.priority == 'Critical' ? 'text-bg-danger' : a.priority == 'High' ? 'text-bg-warning' : a.priority == 'Medium' ? 'text-bg-primary' : 'text-bg-secondary'}">${a.priority}</span></h2>
      <span class="badge text-bg-dark">${a.status}</span>
    </div>
    <p class="my-2"><c:out value="${empty a.description ? 'No description' : a.description}"/></p>
    <p class="small mb-2">Contact:
      <c:choose><c:when test="${not empty a.phone}"><a href="tel:<c:out value='${a.phone}'/>"><c:out value="${a.phone}"/></a></c:when><c:otherwise>not provided</c:otherwise></c:choose><br>
      Location: <c:out value="${empty a.locationAddress ? (a.latitude == null ? 'not available' : '') : a.locationAddress}"/>
      <c:if test="${a.latitude != null}"> (${a.latitude}, ${a.longitude})</c:if></p>
    <div class="d-flex gap-2 flex-wrap">
      <c:if test="${a.latitude != null}"><a class="btn btn-outline-dark btn-sm" target="_blank" rel="noopener" href="https://www.google.com/maps/dir/?api=1&amp;destination=${a.latitude},${a.longitude}">Navigate</a></c:if>
      <c:if test="${not empty nextLabel}">
        <form method="post" action="${ctx}/responder/status">
          <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrf}'/>"><input type="hidden" name="emergencyId" value="${a.id}">
          <button class="btn btn-danger btn-sm">${nextLabel}</button></form>
      </c:if>
    </div>
  </div>
</c:forEach>
<c:if test="${empty assignments}"><p class="text-secondary">No assignments yet. A dispatcher will assign you when needed.</p></c:if>
<%@ include file="/WEB-INF/views/_stafffoot.jspf" %>
</body>
</html>
