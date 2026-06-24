package com.helpstudy.app;

final class StudyNote {
    final long id;
    final String discipline;
    final String title;
    final String body;
    final boolean shared;
    final String owner;

    StudyNote(long id, String discipline, String title, String body, boolean shared, String owner) {
        this.id = id;
        this.discipline = discipline;
        this.title = title;
        this.body = body;
        this.shared = shared;
        this.owner = owner;
    }
}
