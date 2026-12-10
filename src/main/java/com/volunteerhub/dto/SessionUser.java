package com.volunteerhub.dto;

import java.io.Serializable;

/** Thông tin tối thiểu lưu trong session (KHÔNG chứa mật khẩu). */
public class SessionUser implements Serializable {
    private static final long serialVersionUID = 1L;
    private final long id;
    private final String fullName;
    private final String email;
    private final String role;

    public SessionUser(long id, String fullName, String email, String role) {
        this.id = id; this.fullName = fullName; this.email = email; this.role = role;
    }
    public long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
    public String getHomePath() {
        switch (role) {
            case "ADMIN": return "/admin/home";
            case "ORG": return "/org/home";
            default: return "/volunteer/home";
        }
    }
}
