<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Report an emergency"/>
<c:set var="useMap" value="${true}"/>
<%@ include file="/WEB-INF/views/citizen/_head.jspf" %>

<main class="container py-4" style="max-width:760px">
  <h1 class="h3 fw-bold">Report an emergency</h1>
  <p class="notice">Sending this form alerts dispatchers. It does not call anyone. If a life is in danger, <a href="tel:112">call 112 now</a>.</p>

  <c:if test="${not empty error}">
    <div class="alert alert-danger" role="alert"><c:out value="${error}"/></div>
  </c:if>

  <form method="post" action="${ctx}/emergency">
    <fieldset class="mb-4">
      <legend class="h6 fw-semibold">1. What kind of emergency?</legend>
      <div class="row g-2">
        <div class="col-4"><label class="tile"><input type="radio" name="category" value="Medical" required ${selected == 'Medical' ? 'checked' : ''}><span><i class="bi bi-heart-pulse"></i>Medical</span></label></div>
        <div class="col-4"><label class="tile"><input type="radio" name="category" value="Fire" ${selected == 'Fire' ? 'checked' : ''}><span><i class="bi bi-fire"></i>Fire</span></label></div>
        <div class="col-4"><label class="tile"><input type="radio" name="category" value="Road Accident" ${selected == 'Road Accident' ? 'checked' : ''}><span><i class="bi bi-car-front"></i>Road Accident</span></label></div>
        <div class="col-4"><label class="tile"><input type="radio" name="category" value="Police" ${selected == 'Police' ? 'checked' : ''}><span><i class="bi bi-shield-check"></i>Police</span></label></div>
        <div class="col-4"><label class="tile"><input type="radio" name="category" value="Disaster" ${selected == 'Disaster' ? 'checked' : ''}><span><i class="bi bi-cloud-lightning-rain"></i>Disaster</span></label></div>
        <div class="col-4"><label class="tile"><input type="radio" name="category" value="Other" ${selected == 'Other' ? 'checked' : ''}><span><i class="bi bi-exclamation-triangle"></i>Other</span></label></div>
      </div>
    </fieldset>

    <div class="mb-4">
      <div class="d-flex justify-content-between align-items-center mb-2">
        <h2 class="h6 fw-semibold mb-0">2. Where are you?</h2>
        <button type="button" id="detectBtn" class="btn btn-sm btn-outline-dark"><i class="bi bi-crosshair me-1"></i>Use my location</button>
      </div>
      <div id="map" role="application" aria-label="Map. Tap to mark your location."></div>
      <p id="locStatus" class="small text-secondary mt-2 mb-2" role="status" aria-live="polite">Detecting your location&hellip; or tap the map to mark it.</p>
      <input type="hidden" name="lat" id="lat" value="<c:out value='${lat}'/>">
      <input type="hidden" name="lng" id="lng" value="<c:out value='${lng}'/>">
      <input type="hidden" name="locSource" id="locSource" value="<c:out value='${locSource}'/>">
      <label class="form-label small fw-semibold" for="address">Landmark or address (optional)</label>
      <input class="form-control" id="address" name="address" maxlength="255" value="<c:out value='${address}'/>" placeholder="Near the bus stop, building name&hellip;">
    </div>

    <div class="mb-3">
      <label class="form-label h6 fw-semibold" for="description">3. What is happening? (optional)</label>
      <textarea class="form-control" id="description" name="description" rows="3" maxlength="500"><c:out value="${description}"/></textarea>
    </div>

    <div class="mb-4">
      <label class="form-label h6 fw-semibold" for="phone">4. Callback number (optional)</label>
      <input class="form-control" id="phone" name="phone" type="tel" inputmode="tel" maxlength="16" pattern="\+?[0-9 \-]{10,16}" title="10 to 13 digits" value="<c:out value='${phone}'/>" placeholder="Only if you want a call back">
    </div>

    <button class="submit-btn" type="submit"><i class="bi bi-send-fill me-2"></i>Send emergency request</button>
  </form>
</main>

<%@ include file="/WEB-INF/views/citizen/_foot.jspf" %>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script src="${ctx}/js/location.js"></script>
<script src="${ctx}/js/emergency.js"></script>
</body>
</html>
