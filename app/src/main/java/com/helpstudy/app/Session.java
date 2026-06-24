package com.helpstudy.app;

final class Session {
    long userId;
    String userName;
    String userEmail;
    String userRole;

    boolean isAdmin() {
        return "ADMIN".equals(userRole);
    }

    void clear() {
        userId = 0L;
        userName = null;
        userEmail = null;
        userRole = null;
    }
}
