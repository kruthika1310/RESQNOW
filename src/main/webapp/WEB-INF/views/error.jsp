<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="Something went wrong"/>
<%@ include file="/WEB-INF/views/citizen/_head.jspf" %>
<main class="container py-5 text-center" style="max-width:560px">
  <h1 class="display-5 fw-bold">
    <c:choose>
      <c:when test="${pageContext.errorData.statusCode == 404}">Page not found</c:when>
      <c:when test="${pageContext.errorData.statusCode == 403}">Not allowed</c:when>
      <c:otherwise>Something went wrong</c:otherwise>
    </c:choose>
  </h1>
  <p class="text-secondary">The page could not be shown. Please go back and try again.</p>
  <p class="notice text-start">If this is an emergency, <a href="tel:112">call 112 now</a>.</p>
  <a class="btn btn-dark" href="${ctx}/">Back to home</a>
</main>
<%@ include file="/WEB-INF/views/citizen/_foot.jspf" %>
</body>
</html>
