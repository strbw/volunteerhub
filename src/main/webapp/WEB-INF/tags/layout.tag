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
  <link rel="preconnect" href="https://fonts.googleapis.com">
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
  <link href="https://fonts.googleapis.com/css2?family=DM+Sans:wght@400;500;600;700&family=Manrope:wght@500;600;700;800&display=swap" rel="stylesheet">
  <link href="${ctx}/assets/css/style.css?v=20261202" rel="stylesheet">
</head>
<body class="d-flex flex-column min-vh-100">
  <nav class="navbar navbar-expand-lg navbar-dark vh-navbar">
    <div class="container">
      <a class="navbar-brand fw-bold" href="${ctx}/">VolunteerHub</a>
      <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#nav" aria-controls="nav" aria-expanded="false" aria-label="Mở menu điều hướng">
        <span class="vh-menu-icon" aria-hidden="true"><span></span><span></span><span></span></span>
      </button>
      <div class="collapse navbar-collapse" id="nav">
        <ul class="navbar-nav me-auto">
          <li class="nav-item"><a class="nav-link" href="${ctx}/">Trang chủ</a></li>
          <li class="nav-item"><a class="nav-link" href="${ctx}/campaigns">Chiến dịch</a></li>
          <li class="nav-item"><a class="nav-link" href="${ctx}/campaigns/finance">Tài chính</a></li>
          <li class="nav-item"><a class="nav-link" href="${ctx}${empty sessionScope.currentUser ? '/donate' : '/account/donations'}">Quyên góp</a></li>
        </ul>
        <ul class="navbar-nav align-items-lg-center">
          <c:choose>
            <c:when test="${not empty sessionScope.currentUser}">
              <li class="nav-item"><a class="nav-link" href="${ctx}${sessionScope.currentUser.homePath}">Trang của tôi</a></li>
              <c:if test="${sessionScope.currentUser.role == 'ADMIN' || sessionScope.currentUser.role == 'ORG'}">
                <li class="nav-item"><a class="nav-link" href="${ctx}${sessionScope.currentUser.role == 'ADMIN' ? '/admin/stats' : '/org/stats'}">Thống kê</a></li>
              </c:if>
              <li class="nav-item">
                <a class="nav-link" href="${ctx}/account/notifications">
                  Thông báo<c:if test="${unreadNotificationCount != null && unreadNotificationCount > 0}"> <span class="badge text-bg-warning ms-1"><c:out value="${unreadNotificationCount}" /></span></c:if>
                </a>
              </li>
              <li class="nav-item"><a class="nav-link" href="${ctx}/account/profile">Hồ sơ</a></li>
              <li class="nav-item"><span class="navbar-text mx-2">Xin chào, <c:out value="${sessionScope.currentUser.fullName}" /></span></li>
              <li class="nav-item">
                <form method="post" action="${ctx}/auth/logout" class="d-inline">
                  <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                  <button type="submit" class="btn btn-outline-light btn-sm">Đăng xuất</button>
                </form>
              </li>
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
    <c:if test="${not empty sessionScope.flash}">
      <div class="alert alert-success"><c:out value="${sessionScope.flash}" /></div>
      <c:remove var="flash" scope="session" />
    </c:if>
    <c:if test="${not empty sessionScope.flashError}">
      <div class="alert alert-danger"><c:out value="${sessionScope.flashError}" /></div>
      <c:remove var="flashError" scope="session" />
    </c:if>
    <jsp:doBody />
  </main>

  <footer class="vh-footer py-3 text-center small">
    VolunteerHub &copy; 2026 - Đồ án môn học (Client/Server mô hình 3)
  </footer>
  <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/js/bootstrap.bundle.min.js"></script>
  <script src="${ctx}/assets/js/interface.js?v=20261202"></script>
</body>
</html>
