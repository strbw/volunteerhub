<%@ tag language="java" pageEncoding="UTF-8" body-content="scriptless" %>
<%@ attribute name="title" required="false" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:out value="${empty title ? 'VolunteerHub' : title}" /> | VolunteerHub</title>
  <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
  <link href="${ctx}/assets/css/style.css" rel="stylesheet">
</head>
<body class="d-flex flex-column min-vh-100">
  <nav class="navbar navbar-expand-lg navbar-dark vh-navbar">
    <div class="container">
      <a class="navbar-brand fw-bold" href="${ctx}/">VolunteerHub</a>
      <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#nav">
        <span class="navbar-toggler-icon"></span>
      </button>
      <div class="collapse navbar-collapse" id="nav">
        <ul class="navbar-nav me-auto">
          <li class="nav-item"><a class="nav-link" href="${ctx}/">Trang chủ</a></li>
          <li class="nav-item"><a class="nav-link" href="${ctx}/campaigns">Chiến dịch</a></li>
        </ul>
        <ul class="navbar-nav">
          <%-- Module M1 sẽ gán sessionScope.currentUser khi đăng nhập --%>
          <c:choose>
            <c:when test="${not empty sessionScope.currentUser}">
              <li class="nav-item"><span class="navbar-text me-3"><c:out value="${sessionScope.currentUser.fullName}" /></span></li>
              <li class="nav-item"><a class="nav-link" href="${ctx}/auth/logout">Đăng xuất</a></li>
            </c:when>
            <c:otherwise>
              <li class="nav-item"><a class="nav-link" href="${ctx}/auth/login">Đăng nhập</a></li>
              <li class="nav-item"><a class="btn btn-light btn-sm ms-lg-2" href="${ctx}/auth/register">Đăng ký</a></li>
            </c:otherwise>
          </c:choose>
        </ul>
      </div>
    </div>
  </nav>

  <main class="container py-4 flex-grow-1">
    <jsp:doBody />
  </main>

  <footer class="vh-footer py-3 text-center small">
    VolunteerHub &copy; 2026 - Đồ án môn học (Client/Server mô hình 3)
  </footer>

  <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
