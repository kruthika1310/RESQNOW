<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Track request"/>
<%@ include file="/WEB-INF/views/citizen/_head.jspf" %>

<main class="container py-4" style="max-width:760px">
  <h1 class="h3 fw-bold">Track your request</h1>
  <form class="d-flex gap-2 my-3" action="${ctx}/track" method="get">
    <input class="form-control form-control-lg" name="ref" value="<c:out value='${param.ref}'/>" placeholder="RQN-20261201-ABC123" maxlength="25" required aria-label="Reference ID">
    <button class="btn btn-dark px-4" type="submit">Track</button>
  </form>

  <c:if test="${not empty error}">
    <div class="alert alert-warning" role="alert"><c:out value="${error}"/></div>
  </c:if>

  <c:if test="${not empty em}">
    <c:if test="${justSubmitted}">
      <div class="alert alert-success">
        <strong>Your request was received and saved.</strong> Save this reference ID to check progress later.
        A dispatcher has not assigned a responder yet. If life is in danger, call <a href="tel:112">112</a>.
      </div>
    </c:if>

    <div class="p-4 border rounded-4 mb-4">
      <div class="small text-secondary">Reference ID</div>
      <div class="d-flex flex-wrap align-items-center gap-3">
        <span class="ref-box" id="refText"><c:out value="${em.referenceNo}"/></span>
        <button class="btn btn-sm btn-outline-dark" type="button" id="copyBtn"><i class="bi bi-clipboard me-1"></i>Copy</button>
      </div>
      <div class="mt-2 text-secondary small">
        <c:out value="${em.category}"/> &middot;
        submitted <fmt:formatDate value="${em.createdAt}" pattern="dd MMM yyyy, hh:mm a"/>
      </div>
    </div>

    <h2 class="h5 fw-semibold">Status: <c:out value="${em.status}"/></h2>
    <c:choose>
      <c:when test="${em.status == 'Pending'}"><p class="text-secondary">Received. Waiting for a dispatcher to review it and assign a responder. Nobody has been sent yet.</p></c:when>
      <c:when test="${em.status == 'Assigned'}"><p class="text-secondary">A responder has been assigned and has not confirmed yet.</p></c:when>
      <c:when test="${em.status == 'Accepted'}"><p class="text-secondary">The responder has accepted your request.</p></c:when>
      <c:when test="${em.status == 'On the Way'}"><p class="text-secondary">The responder is on the way to your location.</p></c:when>
      <c:when test="${em.status == 'Arrived'}"><p class="text-secondary">The responder has reached your location.</p></c:when>
      <c:when test="${em.status == 'Resolved'}"><p class="text-secondary">This emergency has been marked as resolved.</p></c:when>
      <c:otherwise><p class="text-secondary">This request was cancelled.</p></c:otherwise>
    </c:choose>

    <c:if test="${stepIndex >= 0}">
      <ol class="stepper my-4" aria-label="Progress">
        <c:forEach var="s" items="${steps}" varStatus="v">
          <li class="${v.index < stepIndex ? 'done' : (v.index == stepIndex ? 'now' : '')}"><c:out value="${s}"/></li>
        </c:forEach>
      </ol>
    </c:if>

    <h2 class="h6 fw-semibold mt-4">Timeline</h2>
    <ul class="timeline">
      <c:forEach var="h" items="${history}">
        <li><strong><c:out value="${h.status}"/></strong><br>
          <span class="small text-secondary"><fmt:formatDate value="${h.changedAt}" pattern="dd MMM yyyy, hh:mm a"/></span></li>
      </c:forEach>
    </ul>
    <p class="small text-secondary mt-4">This page checks for updates every 10 seconds. It does not show phone numbers or locations.</p>
  </c:if>
</main>

<%@ include file="/WEB-INF/views/citizen/_foot.jspf" %>
<c:if test="${not empty em}">
<script>
  (function () {
    var status = '<c:out value="${em.status}"/>';
    var ref = '<c:out value="${em.referenceNo}"/>';
    document.getElementById('copyBtn').addEventListener('click', function () {
      if (navigator.clipboard) navigator.clipboard.writeText(ref);
      this.textContent = 'Copied';
    });
    if (status === 'Resolved' || status === 'Cancelled') return;
    setInterval(function () {
      fetch('${ctx}/track?format=json&ref=' + encodeURIComponent(ref))
        .then(function (r) { return r.json(); })
        .then(function (d) { if (d.status && d.status !== status) location.reload(); })
        .catch(function () {});
    }, 10000);
  })();
</script>
</c:if>
</body>
</html>
