<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<c:set var="isEdit" value="${mode == 'edit'}" />
<t:layout title="${isEdit ? 'Sửa chiến dịch' : 'Tạo chiến dịch mới'}">
  <div class="row justify-content-center">
    <div class="col-lg-8">
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h3 class="mb-0"><c:out value="${isEdit ? 'Sửa chiến dịch' : 'Tạo chiến dịch mới'}" /></h3>
        <a class="btn btn-outline-secondary btn-sm" href="${ctx}/org/campaigns">&larr; Quay lại danh sách</a>
      </div>

      <c:if test="${isEdit and campaignStatus == 'REJECTED' and not empty rejectReason}">
        <div class="alert alert-warning">
          <strong>Chiến dịch từng bị từ chối với lý do:</strong> <c:out value="${rejectReason}" />
        </div>
      </c:if>

      <c:if test="${not empty error}">
        <div class="alert alert-danger"><c:out value="${error}" /></div>
      </c:if>

      <form method="post"
            action="${ctx}${isEdit ? '/org/campaigns/edit' : '/org/campaigns/create'}"
            novalidate>
        <input type="hidden" name="_csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
        <c:if test="${isEdit}">
          <input type="hidden" name="id" value="<c:out value='${formId}'/>">
        </c:if>

        <div class="mb-3">
          <label class="form-label" for="title">Tên chiến dịch <span class="text-danger">*</span></label>
          <input type="text" id="title" name="title" class="form-control" maxlength="200"
                 value="<c:out value='${formTitle}'/>" placeholder="Ví dụ: Mang sách đến vùng cao">
        </div>

        <div class="row g-3 mb-3">
          <div class="col-md-6">
            <label class="form-label" for="categoryId">Lĩnh vực (Danh mục) <span class="text-danger">*</span></label>
            <select id="categoryId" name="categoryId" class="form-select">
              <option value="">-- Chọn danh mục --</option>
              <c:forEach var="cat" items="${categories}">
                <c:set var="catIdStr"><c:out value="${cat.id}" /></c:set>
                <option value="${catIdStr}"
                        <c:if test="${formCategoryId == catIdStr}">selected</c:if>>
                  <c:out value="${cat.name}" />
                </option>
              </c:forEach>
            </select>
          </div>
          <div class="col-md-6">
            <label class="form-label" for="location">Địa điểm <span class="text-danger">*</span></label>
            <input type="text" id="location" name="location" class="form-control" maxlength="255"
                   value="<c:out value='${formLocation}'/>" placeholder="Ví dụ: Quy Nhơn, Gia Lai">
          </div>
        </div>

        <div class="row g-3 mb-3">
          <div class="col-md-6">
            <label class="form-label" for="startDate">Thời gian bắt đầu (giờ VN) <span class="text-danger">*</span></label>
            <input type="datetime-local" id="startDate" name="startDate" class="form-control"
                   value="<c:out value='${formStartDate}'/>">
          </div>
          <div class="col-md-6">
            <label class="form-label" for="endDate">Thời gian kết thúc (giờ VN) <span class="text-danger">*</span></label>
            <input type="datetime-local" id="endDate" name="endDate" class="form-control"
                   value="<c:out value='${formEndDate}'/>">
          </div>
        </div>

        <div class="row g-3 mb-3">
          <div class="col-md-6">
            <label class="form-label" for="quota">Số lượng tình nguyện viên cần (&gt; 0) <span class="text-danger">*</span></label>
            <input type="text" inputmode="numeric" id="quota" name="quota" class="form-control"
                   value="<c:out value='${formQuota}'/>" placeholder="Ví dụ: 20">
          </div>
          <div class="col-md-6">
            <label class="form-label" for="goalAmount">Mục tiêu quyên góp (VNĐ, &ge; 0)</label>
            <input type="text" inputmode="numeric" id="goalAmount" name="goalAmount" class="form-control"
                   value="<c:out value='${empty formGoalAmount ? "0" : formGoalAmount}'/>" placeholder="Ví dụ: 5000000">
          </div>
        </div>

        <div class="mb-4">
          <label class="form-label" for="description">Mô tả chi tiết</label>
          <textarea id="description" name="description" rows="5" class="form-control"
                    placeholder="Nội dung hoạt động, kế hoạch triển khai, yêu cầu đối với tình nguyện viên..."><c:out value="${formDescription}" /></textarea>
        </div>

        <div class="d-flex gap-2">
          <button type="submit" class="btn btn-success">
            <c:out value="${isEdit ? 'Lưu thay đổi' : 'Lưu bản nháp (DRAFT)'}" />
          </button>
          <a class="btn btn-outline-secondary" href="${ctx}/org/campaigns">Hủy bỏ</a>
        </div>
      </form>
    </div>
  </div>
</t:layout>
