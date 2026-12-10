package com.volunteerhub.controller;

import static org.junit.jupiter.api.Assertions.*;

import com.volunteerhub.dto.OwnCampaign;
import com.volunteerhub.dto.RegistrationView;
import com.volunteerhub.dto.SessionUser;
import com.volunteerhub.service.CampaignLifecycleService;
import com.volunteerhub.service.RegistrationService;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

class RegistrationServletSecurityTest {

    private static final SessionUser ORG2 = new SessionUser(3L, "Trần Thị Lan", "org2@vh.com", "ORG");
    private static final SessionUser VOL2 = new SessionUser(5L, "Phạm Thu Hà", "vol2@vh.com", "VOLUNTEER");

    private static class ResponseCapture {
        int errorCode;
        String redirect;
    }

    private static HttpSession mockSession(SessionUser user) {
        Map<String, Object> attrs = new HashMap<>();
        attrs.put("currentUser", user);
        return (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[] { HttpSession.class },
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getAttribute":
                            return attrs.get(args[0]);
                        case "setAttribute":
                            attrs.put((String) args[0], args[1]);
                            return null;
                        default:
                            return null;
                    }
                });
    }

    private static HttpServletRequest mockRequest(String servletPath, Map<String, String> params, HttpSession session) {
        Map<String, Object> attrs = new HashMap<>();
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[] { HttpServletRequest.class },
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getServletPath":
                            return servletPath;
                        case "getContextPath":
                            return "/volunteerhub";
                        case "getParameter":
                            return params.get(args[0]);
                        case "getSession":
                            return session;
                        case "setAttribute":
                            attrs.put((String) args[0], args[1]);
                            return null;
                        case "getAttribute":
                            return attrs.get(args[0]);
                        default:
                            return null;
                    }
                });
    }

    private static HttpServletResponse mockResponse(ResponseCapture cap) {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[] { HttpServletResponse.class },
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "sendError":
                            cap.errorCode = (Integer) args[0];
                            return null;
                        case "sendRedirect":
                            cap.redirect = (String) args[0];
                            return null;
                        default:
                            return null;
                    }
                });
    }

    @Test
    void orgRegistrationServlet_doGet_returns403OnForeignCampaignIdor() throws Exception {
        RegistrationService regService = new RegistrationService() {
            @Override
            public List<OwnCampaign> ownCampaigns(SessionUser actor) {
                return Collections.emptyList();
            }

            @Override
            public List<RegistrationView> listForCampaign(SessionUser actor, long campaignId) {
                throw new SecurityException("Không đủ quyền");
            }
        };
        OrgRegistrationServlet servlet = new OrgRegistrationServlet(regService, new CampaignLifecycleService());
        ResponseCapture cap = new ResponseCapture();

        servlet.doGet(
                mockRequest("/org/registrations", Map.of("campaignId", "1"), mockSession(ORG2)),
                mockResponse(cap));

        assertEquals(HttpServletResponse.SC_FORBIDDEN, cap.errorCode);
        assertNull(cap.redirect);
    }

    @Test
    void orgRegistrationServlet_doPost_returns403OnForeignApproveAndStart() throws Exception {
        RegistrationService regService = new RegistrationService() {
            @Override
            public void approve(SessionUser actor, long registrationId) {
                throw new SecurityException("Không đủ quyền");
            }
        };
        CampaignLifecycleService lifecycle = new CampaignLifecycleService() {
            @Override
            public void start(SessionUser actor, long campaignId) {
                throw new SecurityException("Không đủ quyền");
            }
        };
        OrgRegistrationServlet servlet = new OrgRegistrationServlet(regService, lifecycle);

        ResponseCapture capApprove = new ResponseCapture();
        servlet.doPost(
                mockRequest("/org/registrations/approve", Map.of("id", "1", "campaignId", "1"), mockSession(ORG2)),
                mockResponse(capApprove));
        assertEquals(HttpServletResponse.SC_FORBIDDEN, capApprove.errorCode);
        assertNull(capApprove.redirect);

        ResponseCapture capStart = new ResponseCapture();
        servlet.doPost(
                mockRequest("/org/campaigns/start", Map.of("campaignId", "1"), mockSession(ORG2)),
                mockResponse(capStart));
        assertEquals(HttpServletResponse.SC_FORBIDDEN, capStart.errorCode);
        assertNull(capStart.redirect);
    }

    @Test
    void registrationServlet_doPost_returns403OnForeignCancelIdor() throws Exception {
        RegistrationService regService = new RegistrationService() {
            @Override
            public void cancel(SessionUser actor, long registrationId) {
                throw new SecurityException("Không đủ quyền");
            }
        };
        RegistrationServlet servlet = new RegistrationServlet(regService);
        ResponseCapture cap = new ResponseCapture();

        servlet.doPost(
                mockRequest("/volunteer/cancel", Map.of("id", "1"), mockSession(VOL2)),
                mockResponse(cap));

        assertEquals(HttpServletResponse.SC_FORBIDDEN, cap.errorCode);
        assertNull(cap.redirect);
    }
}
