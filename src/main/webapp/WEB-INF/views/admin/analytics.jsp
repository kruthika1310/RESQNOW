<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="pageTitle" value="Analytics"/>
<%@ include file="/WEB-INF/views/_staffhead.jspf" %>
<h1 class="h3 fw-bold mb-3">Analytics</h1>
<div class="row g-3 mb-3">
  <div class="col-6 col-lg-3"><div class="card stat-card p-3"><span class="small text-secondary">Total requests</span><span class="num">${stats.total}</span></div></div>
  <div class="col-6 col-lg-3"><div class="card stat-card p-3"><span class="small text-secondary">Avg. time to arrival</span><span class="num">
    <c:choose><c:when test="${not empty avgResponse}"><fmt:formatNumber value="${avgResponse}" maxFractionDigits="1"/> min</c:when><c:otherwise>&mdash;</c:otherwise></c:choose></span></div></div>
</div>
<div class="row g-3">
  <div class="col-lg-6"><div class="card p-3"><h2 class="h6 fw-semibold">Emergency categories</h2><canvas id="catChart" height="220"></canvas></div></div>
  <div class="col-lg-6"><div class="card p-3"><h2 class="h6 fw-semibold">Pending vs active vs completed</h2><canvas id="stChart" height="220"></canvas></div></div>
</div>
<%@ include file="/WEB-INF/views/_stafffoot.jspf" %>
<script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.3/dist/chart.umd.min.js"></script>
<script>
  new Chart(document.getElementById('catChart'), {
    type: 'doughnut',
    data: {
      labels: [<c:forEach var="c" items="${categories}" varStatus="v">"${c.key}"${v.last ? '' : ','}</c:forEach>],
      datasets: [{ data: [<c:forEach var="c" items="${categories}" varStatus="v">${c.value}${v.last ? '' : ','}</c:forEach>],
        backgroundColor: ['#E5202E', '#F2A900', '#16305C', '#0F8B8D', '#7A4BD6', '#8A94A6'] }]
    },
    options: { plugins: { legend: { position: 'bottom' } } }
  });
  new Chart(document.getElementById('stChart'), {
    type: 'bar',
    data: { labels: ['Pending', 'Active', 'Completed'],
      datasets: [{ label: 'Emergencies', data: [${stats.pending}, ${stats.active}, ${stats.completed}],
        backgroundColor: ['#E5202E', '#F2A900', '#0F8B8D'] }] },
    options: { plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true, ticks: { precision: 0 } } } }
  });
</script>
</body>
</html>
