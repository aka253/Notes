package com.example.notes.storage;

import android.content.Context;
import android.util.Log;

import com.example.notes.model.Note;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class TextFileStorage {

    private static final String TAG = "TextFileStorage";
    private static final String FOLDER_NAME = "Notes";
    private final File notesDir;

    public TextFileStorage(Context context) {
        File baseDir = context.getExternalFilesDir(null);
        if (baseDir == null) {
            baseDir = context.getFilesDir();
        }
        notesDir = new File(baseDir, FOLDER_NAME);
        if (!notesDir.exists()) {
            boolean created = notesDir.mkdirs();
            Log.d(TAG, "Notes directory created: " + created);
        }
    }

    public static String sanitizeFilename(String name) {
        if (name == null) return "Untitled";
        return name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    public File saveNoteToFile(Note note) {
        String safeName = sanitizeFilename(note.getName());
        File file = new File(notesDir, safeName + ".txt");
        try (FileWriter writer = new FileWriter(file, false)) {
            writer.write(note.getText() != null ? note.getText() : "");
            writer.flush();
            if (note.getUpdatedAt() > 0) {
                file.setLastModified(note.getUpdatedAt());
            }
            return file;
        } catch (IOException e) {
            Log.e(TAG, "Error writing note to text file: " + file.getAbsolutePath(), e);
            return null;
        }
    }

    public boolean deleteNoteFile(String name) {
        String safeName = sanitizeFilename(name);
        File file = new File(notesDir, safeName + ".txt");
        if (file.exists()) {
            return file.delete();
        }
        return false;
    }

    public String readTextFromFile(File file) {
        StringBuilder content = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            boolean firstLine = true;
            while ((line = br.readLine()) != null) {
                if (!firstLine) {
                    content.append("\n");
                }
                content.append(line);
                firstLine = false;
            }
        } catch (IOException e) {
            Log.e(TAG, "Error reading text file: " + file.getAbsolutePath(), e);
        }
        return content.toString();
    }

    public List<File> getAllTextFiles() {
        List<File> result = new ArrayList<>();
        File[] files = notesDir.listFiles((dir, name) -> name.endsWith(".txt"));
        if (files != null) {
            for (File f : files) {
                result.add(f);
            }
        }
        return result;
    }
}
