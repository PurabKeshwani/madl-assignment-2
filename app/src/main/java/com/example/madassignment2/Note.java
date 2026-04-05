// FILE: app/src/main/java/com/example/madassignment2/Note.java
package com.example.madassignment2;

public class Note {
    private int id;
    private String title;
    private String description;
    private String imagePath;
    private String date;
    private int reminderFlag;

    public Note(int id, String title, String description, String imagePath, String date, int reminderFlag) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.imagePath = imagePath;
        this.date = date;
        this.reminderFlag = reminderFlag;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public int getReminderFlag() { return reminderFlag; }
    public void setReminderFlag(int reminderFlag) { this.reminderFlag = reminderFlag; }
}
