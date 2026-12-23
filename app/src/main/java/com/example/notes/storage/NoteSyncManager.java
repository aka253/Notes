package com.example.notes.storage;

import com.example.notes.db.NotesDbHelper;
import com.example.notes.model.Note;

import java.io.File;
import java.util.List;

public class NoteSyncManager {

    private final NotesDbHelper dbHelper;
    private final TextFileStorage fileStorage;

    public NoteSyncManager(NotesDbHelper dbHelper, TextFileStorage fileStorage) {
        this.dbHelper = dbHelper;
        this.fileStorage = fileStorage;
    }

    public int sync() {
        int changesCount = 0;

        // 1. Scan text files and update/insert into DB
        List<File> textFiles = fileStorage.getAllTextFiles();
        for (File file : textFiles) {
            String fileNameWithExt = file.getName();
            String noteName = fileNameWithExt.substring(0, fileNameWithExt.length() - 4); // strip .txt

            long fileLastModified = file.lastModified();
            String fileContent = fileStorage.readTextFromFile(file);

            Note dbNote = dbHelper.getNoteByName(noteName);
            if (dbNote != null) {
                // Compare timestamps
                if (fileLastModified > dbNote.getUpdatedAt() + 1000) { // file is newer by >1s
                    dbNote.setText(fileContent);
                    dbNote.setUpdatedAt(fileLastModified);
                    dbHelper.updateNote(dbNote);
                    changesCount++;
                } else if (dbNote.getUpdatedAt() > fileLastModified + 1000) { // DB is newer
                    fileStorage.saveNoteToFile(dbNote);
                    changesCount++;
                }
            } else {
                // New note from file system!
                Note newNote = new Note(noteName, fileContent);
                newNote.setUpdatedAt(fileLastModified);
                dbHelper.insertNote(newNote);
                changesCount++;
            }
        }

        // 2. Scan active DB notes and ensure text files exist on disk
        List<Note> activeNotes = dbHelper.getNotes(false, null);
        for (Note note : activeNotes) {
            String safeName = TextFileStorage.sanitizeFilename(note.getName());
            boolean fileExists = false;
            for (File file : textFiles) {
                if (file.getName().equalsIgnoreCase(safeName + ".txt")) {
                    fileExists = true;
                    break;
                }
            }
            if (!fileExists) {
                fileStorage.saveNoteToFile(note);
                changesCount++;
            }
        }

        return changesCount;
    }
}
