package com.helpstudy.app;

final class User {
    final long id;
    final String name;
    final String email;
    final String role;
    final boolean confirmed;

    User(long id, String name, String email, String role, boolean confirmed) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
        this.confirmed = confirmed;
    }
}
