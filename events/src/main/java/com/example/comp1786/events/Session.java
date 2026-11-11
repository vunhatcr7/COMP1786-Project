package com.example.comp1786.events;

final class Session {
    final long id, eventId;
    final String name, time, speaker, room, type, description;

    Session(long id, long eventId, String name, String time, String speaker, String room,
            String type, String description) {
        this.id = id;
        this.eventId = eventId;
        this.name = name;
        this.time = time;
        this.speaker = speaker;
        this.room = room;
        this.type = type;
        this.description = description;
    }
}
