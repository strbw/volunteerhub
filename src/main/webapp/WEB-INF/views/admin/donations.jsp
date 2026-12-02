<%@ page contentType="text/html; charset=UTF-8"
         pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fmt" uri="http://java.sun.com/jsp/jstl/fmt" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>

<t:layout title="Danh sách quyên góp">
    <h1 class="h3 mb-3">Danh sách quyên góp</h1>

    <c:url var="searchUrl" value="/admin/donations" />

    <form method="get" action="${searchUrl}" class="mb-4">
        <label for="campaignId" class="form-label">
            Mã chiến dịch
        </label>

        <div class="d-flex gap-2">
            <input type="number"
                   id="campaignId"
                   name="campaignId"
                   min="1"
                   required
                   value="${campaignId}"
                   class="form-control">

            <button type="submit" class="btn btn-primary">
                Xem
            </button>
        </div>
    </form>

    <c:if test="${not empty error}">
        <div class="alert alert-danger">
            <c:out value="${error}" />
        </div>
    </c:if>

    <c:if test="${searched}">
        <c:choose>
            <c:when test="${empty donations}">
                <p>Không có khoản quyên góp nào cho mã chiến dịch này.</p>
            </c:when>

            <c:otherwise>
                <fmt:setLocale value="vi_VN" />

                <div class="table-responsive">
                    <table class="table table-bordered table-striped">
                        <thead>
                            <tr>
                                <th>Mã</th>
                                <th>Người quyên góp</th>
                                <th>Số tiền</th>
                                <th>Lời nhắn</th>
                                <th>Ẩn danh</th>
                                <th>Trạng thái</th>
                            </tr>
                        </thead>

                        <tbody>
                            <c:forEach var="donation" items="${donations}">
                                <tr>
                                    <td>
                                        <c:out value="${donation.id}" />
                                    </td>
                                    <td>
                                        <c:out value="${donation.donorName}" />
                                    </td>
                                    <td>
                                        <fmt:formatNumber
                                            value="${donation.amount}"
                                            maxFractionDigits="0" /> đ
                                    </td>
                                    <td>
                                        <c:out value="${donation.message}" />
                                    </td>
                                    <td>
                                        ${donation.anonymous ? 'Có' : 'Không'}
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${donation.status == 'CONFIRMED'}">
                                                Đã xác nhận
                                            </c:when>
                                            <c:when test="${donation.status == 'REJECTED'}">
                                                Đã từ chối
                                            </c:when>
                                            <c:otherwise>
                                                Chờ xác nhận
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </c:otherwise>
        </c:choose>
    </c:if>
</t:layout>