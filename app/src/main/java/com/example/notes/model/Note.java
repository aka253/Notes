package com.example.notes.model;

import java.util.Objects;

public class Note {
    private long id;
    private String name;
    private String text;
    private boolean isTrashed;
    private long updatedAt;

    public Note(long id, String name, String text, boolean isTrashed, long updatedAt) {
        this.id = id;
        this.name = name;
        this.text = text;
        this.isTrashed = isTrashed;
        this.updatedAt = updatedAt;
    }

    public Note(String name, String text) {
        this(-1, name, text, false, System.currentTimeMillis());
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean isTrashed() {
        return isTrashed;
    }

    public void setTrashed(boolean trashed) {
        isTrashed = trashed;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Note note = (Note) o;
        return id == note.id && isTrashed == note.isTrashed && Objects.equals(name, note.name) && Objects.equals(text, note.text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, text, isTrashed);
    }
}
