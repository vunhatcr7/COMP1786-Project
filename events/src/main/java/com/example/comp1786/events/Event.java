package com.example.comp1786.events;

final class Event {
    final long id;
    final String name, date, location, organiser, type, status;
    final String description, email, phone;
    final String publicId;

    Event(long id, String name, String date, String location, String organiser,
          String type, String status) {
        this(id, name, date, location, organiser, type, status, "", "", "");
    }

    Event(long id, String name, String date, String location, String organiser,
          String type, String status, String description, String email, String phone) {
        this(id, name, date, location, organiser, type, status, description, email, phone, "");
    }

    Event(long id, String name, String date, String location, String organiser,
          String type, String status, String description, String email, String phone, String publicId) {
        this.id = id;
        this.name = name;
        this.date = date;
        this.location = location;
        this.organiser = organiser;
        this.type = type;
        this.status = status;
        this.description = description;
        this.email = email;
        this.phone = phone;
        this.publicId = publicId;
    }
}
