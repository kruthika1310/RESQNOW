<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Emergency help"/>
<%@ include file="/WEB-INF/views/citizen/_head.jspf" %>

<header class="hero">
  <div class="container">
    <div class="row align-items-center g-5">
      <div class="col-lg-5 order-lg-2 text-center">
        <a class="sos-btn" href="${ctx}/emergency" aria-label="Report an emergency">SOS<small>Report an emergency</small></a>
      </div>
      <div class="col-lg-7 order-lg-1">
        <h1>Emergency help, without signing up.</h1>
        <p class="lead mt-3">Tell us what is wrong and where you are. A dispatcher reviews your request and assigns the nearest available responder.</p>
        <div id="locChip" class="loc-chip mt-2" role="status" aria-live="polite">
          <i class="bi bi-geo-alt-fill"></i><span id="locText">Detecting your location&hellip;</span>
        </div>
        <p class="mt-4 mb-1"><a class="btn btn-outline-light" href="tel:112"><i class="bi bi-telephone-fill me-2"></i>Call 112 directly</a></p>
        <p class="small text-white-50">A phone call is separate from this website and does not send your request here.</p>
      </div>
    </div>
  </div>
</header>

<section class="py-5">
  <div class="container">
    <h2 class="h3 fw-bold mb-4">What do you need help with?</h2>
    <div class="row g-3">
      <div class="col-6 col-lg-4"><a class="cat-card" href="${ctx}/emergency?type=Medical"><i class="bi bi-heart-pulse"></i>Medical Emergency</a></div>
      <div class="col-6 col-lg-4"><a class="cat-card" href="${ctx}/emergency?type=Fire"><i class="bi bi-fire"></i>Fire Emergency</a></div>
      <div class="col-6 col-lg-4"><a class="cat-card" href="${ctx}/emergency?type=Road%20Accident"><i class="bi bi-car-front"></i>Road Accident</a></div>
      <div class="col-6 col-lg-4"><a class="cat-card" href="${ctx}/emergency?type=Police"><i class="bi bi-shield-check"></i>Police Assistance</a></div>
      <div class="col-6 col-lg-4"><a class="cat-card" href="${ctx}/emergency?type=Disaster"><i class="bi bi-cloud-lightning-rain"></i>Disaster Response</a></div>
      <div class="col-6 col-lg-4"><a class="cat-card" href="${ctx}/emergency?type=Other"><i class="bi bi-exclamation-triangle"></i>Other Emergency</a></div>
    </div>
  </div>
</section>
<section class="py-4 bg-light">
  <div class="container text-center">
    <h2 class="h4 fw-bold mb-3">Staff Portal</h2>
    <p class="text-secondary">Authorized staff can access their dashboards here.</p>

    <div class="d-flex justify-content-center gap-3 flex-wrap">
      <a href="${ctx}/login?role=admin"
         class="btn btn-dark px-4">
        Admin Login
      </a>

      <a href="${ctx}/login?role=responder"
         class="btn btn-outline-dark px-4">
        Responder Login
      </a>
    </div>
  </div>
</section>

<section class="alt py-5">
  <div class="container">
    <h2 class="h3 fw-bold mb-4">How it works</h2>
    <div class="row g-4">
      <div class="col-md-4 d-flex gap-3"><div class="step-no">1</div><div><h3 class="h6 fw-semibold">Send a request</h3><p class="text-secondary mb-0">Press SOS, choose the emergency type and send. No account and no phone number needed.</p></div></div>
      <div class="col-md-4 d-flex gap-3"><div class="step-no">2</div><div><h3 class="h6 fw-semibold">Share your location</h3><p class="text-secondary mb-0">Allow location access or mark your position on the map. If both fail, you can still send the request.</p></div></div>
      <div class="col-md-4 d-flex gap-3"><div class="step-no">3</div><div><h3 class="h6 fw-semibold">Track with your ID</h3><p class="text-secondary mb-0">You get a reference ID. The status changes to Assigned only after a dispatcher sends a responder.</p></div></div>
    </div>
  </div>
</section>

<section class="py-5">
  <div class="container" style="max-width:640px">
    <h2 class="h4 fw-bold">Already sent a request?</h2>
    <form class="d-flex gap-2 mt-3" action="${ctx}/track" method="get">
      <input class="form-control form-control-lg" name="ref" placeholder="RQN-20261201-ABC123" maxlength="25" required aria-label="Reference ID">
      <button class="btn btn-dark px-4" type="submit">Track</button>
    </form>
  </div>
</section>

<%@ include file="/WEB-INF/views/citizen/_foot.jspf" %>
<script src="${ctx}/js/location.js"></script>
<script>
  RQLoc.detect(function (p) {
    var chip = document.getElementById('locChip');
    document.getElementById('locText').textContent = RQLoc.message(p);
    chip.className = 'loc-chip mt-2' + (p.state === 'found' ? ' ok' : (p.state === 'detecting' ? '' : ' bad'));
  });
</script>
</body>
</html>
