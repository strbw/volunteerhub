<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<t:layout title="Quyên góp">
  <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <h1 class="h3 mb-0">
      <c:choose>
        <c:when test="${not empty campaign}">
          Quyên góp: <c:out value="${campaign.title}" />
        </c:when>
        <c:otherwise>Quyên góp cho chiến dịch</c:otherwise>
      </c:choose>
    </h1>
    <c:if test="${not empty sessionScope.currentUser}">
      <a class="btn btn-outline-primary btn-sm" href="${ctx}/account/donations">Lịch sử quyên góp của tôi</a>
    </c:if>
  </div>

  <c:if test="${not empty error}">
    <div class="alert alert-danger" role="alert"><c:out value="${error}" /></div>
  </c:if>

  <form method="get" action="${ctx}/donate" class="row g-2 align-items-end mb-4">
    <div class="col-md-8">
      <label class="form-label" for="selectCampaign">Chọn chiến dịch đang nhận quyên góp</label>
      <select class="form-select" id="selectCampaign" name="campaignId" required>
        <option value="">-- Chọn chiến dịch --</option>
        <c:forEach items="${acceptingCampaigns}" var="c">
          <option value="${c.id}" ${campaign != null && campaign.id == c.id ? 'selected' : ''}>
            #${c.id} — <c:out value="${c.title}" />
          </option>
        </c:forEach>
      </select>
    </div>
    <div class="col-md-4">
      <button class="btn btn-primary" type="submit">Mở biểu mẫu quyên góp</button>
    </div>
  </form>

  <c:choose>
    <c:when test="${not empty campaign}">
      <jsp:include page="/WEB-INF/views/fragments/donate-form.jsp" />
    </c:when>
    <c:otherwise>
      <div class="alert alert-light border">
        Hãy chọn một chiến dịch ở trên (hoặc truy cập trực tiếp <code>/donate?campaignId=1</code>) để xem tổng thu, danh sách nhà hảo tâm và gửi quyên góp.
      </div>
    </c:otherwise>
  </c:choose>
</t:layout>
