package com.example.notes;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.notes.db.NotesDbHelper;
import com.example.notes.model.Note;
import com.example.notes.storage.NoteSyncManager;
import com.example.notes.storage.TextFileStorage;
import com.example.notes.ui.NoteAdapter;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.util.List;

public class MainActivity extends AppCompatActivity implements NoteAdapter.OnNoteActionListener {

    private NotesDbHelper dbHelper;
    private TextFileStorage fileStorage;
    private NoteSyncManager syncManager;

    private RecyclerView rvNotes;
    private TextView tvEmpty;
    private TextInputEditText etSearch;
    private TabLayout tabLayout;
    private FloatingActionButton fabAddNote;
    private NoteAdapter adapter;

    private boolean isTrashTab = false;
    private String currentSearchQuery = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        dbHelper = new NotesDbHelper(this);
        fileStorage = new TextFileStorage(this);
        syncManager = new NoteSyncManager(dbHelper, fileStorage);

        rvNotes = findViewById(R.id.rv_notes);
        tvEmpty = findViewById(R.id.tv_empty);
        etSearch = findViewById(R.id.et_search);
        tabLayout = findViewById(R.id.tab_layout);
        fabAddNote = findViewById(R.id.fab_add_note);

        adapter = new NoteAdapter(this);
        rvNotes.setLayoutManager(new LinearLayoutManager(this));
        rvNotes.setAdapter(adapter);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isTrashTab = (tab.getPosition() == 1);
                fabAddNote.setVisibility(isTrashTab ? View.GONE : View.VISIBLE);
                loadNotes();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString();
                loadNotes();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        fabAddNote.setOnClickListener(v -> showNoteEditorDialog(null));

        loadNotes();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 101, 0, getString(R.string.action_sync))
                .setIcon(android.R.drawable.ic_popup_sync)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 101) {
            performSync();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadNotes() {
        List<Note> notes = dbHelper.getNotes(isTrashTab, currentSearchQuery);

        if (!isTrashTab) {
            List<File> files = fileStorage.getAllTextFiles();
            for (File file : files) {
                String fileName = file.getName();
                if (!fileName.endsWith(".txt")) continue;
                String noteName = fileName.substring(0, fileName.length() - 4);

                boolean existsInDb = false;
                for (Note n : notes) {
                    if (n.getName().equalsIgnoreCase(noteName)) {
                        existsInDb = true;
                        break;
                    }
                }
                if (!existsInDb) {
                    boolean matchesQuery = currentSearchQuery == null || currentSearchQuery.trim().isEmpty()
                            || noteName.toLowerCase().contains(currentSearchQuery.trim().toLowerCase());
                    if (matchesQuery) {
                        String content = fileStorage.readTextFromFile(file);
                        Note fileNote = new Note(noteName, content);
                        fileNote.setUpdatedAt(file.lastModified());
                        notes.add(fileNote);
                    }
                }
            }
        }

        adapter.setNotes(notes);

        if (notes.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            tvEmpty.setText(isTrashTab ? R.string.empty_trash_msg : R.string.empty_notes_msg);
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
    }

    private void performSync() {
        int updatedCount = syncManager.sync();
        loadNotes();
        Snackbar.make(rvNotes, getString(R.string.sync_completed, updatedCount), Snackbar.LENGTH_LONG).show();
    }

    private void showNoteEditorDialog(final Note noteToEdit) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_note_editor, null);
        builder.setView(dialogView);

        final TextView tvTitle = dialogView.findViewById(R.id.tv_dialog_title);
        final TextInputLayout tilName = dialogView.findViewById(R.id.til_note_name);
        final TextInputEditText etName = dialogView.findViewById(R.id.et_note_name);
        final TextInputLayout tilText = dialogView.findViewById(R.id.til_note_text);
        final TextInputEditText etText = dialogView.findViewById(R.id.et_note_text);
        final MaterialCheckBox cbSaveSqlite = dialogView.findViewById(R.id.cb_save_sqlite);
        final MaterialCheckBox cbSaveTxt = dialogView.findViewById(R.id.cb_save_txt);
        final TextView tvStorageError = dialogView.findViewById(R.id.tv_storage_error);

        boolean isEdit = (noteToEdit != null);
        if (isEdit) {
            tvTitle.setText(R.string.edit_note);
            etName.setText(noteToEdit.getName());
            etText.setText(noteToEdit.getText());
        } else {
            tvTitle.setText(R.string.add_note);
        }

        builder.setPositiveButton(R.string.save, null); // Set listener to null initially to override auto-dismiss
        builder.setNegativeButton(R.string.cancel, (dialog, which) -> dialog.dismiss());

        final AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            String text = etText.getText() != null ? etText.getText().toString().trim() : "";

            boolean saveSqlite = cbSaveSqlite.isChecked();
            boolean saveTxt = cbSaveTxt.isChecked();

            boolean isValid = true;

            // 1. Validate Note Name
            if (name.isEmpty()) {
                tilName.setError(getString(R.string.error_empty_name));
                isValid = false;
            } else {
                tilName.setError(null);
            }

            // 2. Validate Note Text Content (Cannot be empty)
            if (text.isEmpty()) {
                tilText.setError(getString(R.string.error_empty_text));
                isValid = false;
            } else {
                tilText.setError(null);
            }

            // 3. Validate Storage Selection (Must choose at least one: SQLite or Text File)
            if (!saveSqlite && !saveTxt) {
                tvStorageError.setVisibility(View.VISIBLE);
                tvStorageError.setText(R.string.error_no_storage_selected);
                isValid = false;
            } else {
                tvStorageError.setVisibility(View.GONE);
            }

            if (!isValid) {
                return;
            }

            long excludeId = isEdit ? noteToEdit.getId() : -1;
            boolean nameExists = dbHelper.isNameExists(name, excludeId);

            if (nameExists) {
                // Prompt user for duplicate name!
                showDuplicateNamePrompt(name, text, saveSqlite, saveTxt, noteToEdit, dialog);
            } else {
                saveNote(name, text, saveSqlite, saveTxt, noteToEdit);
                dialog.dismiss();
            }
        });
    }

    private void showDuplicateNamePrompt(final String name, final String text, final boolean saveSqlite, final boolean saveTxt, final Note noteToEdit, final AlertDialog editorDialog) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.duplicate_name_title)
                .setMessage(getString(R.string.duplicate_name_msg, name))
                .setPositiveButton(R.string.btn_overwrite, (d, which) -> {
                    Note existingNote = dbHelper.getNoteByName(name);
                    if (existingNote != null) {
                        if (noteToEdit != null && noteToEdit.getId() != existingNote.getId()) {
                            if (noteToEdit.getId() != -1) {
                                dbHelper.deleteNote(noteToEdit.getId());
                            }
                            if (noteToEdit.getName() != null) {
                                fileStorage.deleteNoteFile(noteToEdit.getName());
                            }
                        }
                        existingNote.setText(text);
                        existingNote.setUpdatedAt(System.currentTimeMillis());
                        if (saveSqlite) {
                            dbHelper.updateNote(existingNote);
                        } else {
                            dbHelper.deleteNote(existingNote.getId());
                        }
                        if (saveTxt) {
                            fileStorage.saveNoteToFile(existingNote);
                        } else {
                            fileStorage.deleteNoteFile(name);
                        }
                        Toast.makeText(MainActivity.this, R.string.note_saved, Toast.LENGTH_SHORT).show();
                        loadNotes();
                    }
                    editorDialog.dismiss();
                })
                .setNegativeButton(R.string.btn_change_name, (d, which) -> {
                    // Do nothing, leave editor open so user can change note name
                    d.dismiss();
                })
                .show();
    }

    private void saveNote(String name, String text, boolean saveSqlite, boolean saveTxt, Note noteToEdit) {
        String oldName = noteToEdit != null ? noteToEdit.getName() : null;

        if (saveSqlite) {
            if (noteToEdit != null && noteToEdit.getId() != -1) {
                noteToEdit.setName(name);
                noteToEdit.setText(text);
                dbHelper.updateNote(noteToEdit);
            } else {
                Note newNote = new Note(name, text);
                dbHelper.insertNote(newNote);
            }
        } else if (noteToEdit != null && noteToEdit.getId() != -1) {
            // Unchecked SQLite on an existing note -> remove from SQLite DB
            dbHelper.deleteNote(noteToEdit.getId());
        }

        if (saveTxt) {
            if (oldName != null && !oldName.equals(name)) {
                fileStorage.deleteNoteFile(oldName);
            }
            Note fileNote = (noteToEdit != null) ? noteToEdit : new Note(name, text);
            fileNote.setName(name);
            fileNote.setText(text);
            fileStorage.saveNoteToFile(fileNote);
        } else if (oldName != null) {
            fileStorage.deleteNoteFile(oldName);
        } else {
            fileStorage.deleteNoteFile(name);
        }

        Toast.makeText(this, R.string.note_saved, Toast.LENGTH_SHORT).show();
        loadNotes();
    }

    @Override
    public void onEdit(Note note) {
        showNoteEditorDialog(note);
    }

    @Override
    public void onTrash(Note note) {
        dbHelper.setTrashed(note.getId(), true);
        fileStorage.deleteNoteFile(note.getName());
        Toast.makeText(this, R.string.note_trashed, Toast.LENGTH_SHORT).show();
        loadNotes();
    }

    @Override
    public void onRestore(Note note) {
        dbHelper.setTrashed(note.getId(), false);
        fileStorage.saveNoteToFile(note);
        Toast.makeText(this, R.string.note_restored, Toast.LENGTH_SHORT).show();
        loadNotes();
    }

    @Override
    public void onDeletePermanently(final Note note) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.confirm_delete_title)
                .setMessage(getString(R.string.confirm_delete_msg, note.getName()))
                .setPositiveButton(R.string.permanent_delete, (dialog, which) -> {
                    dbHelper.deleteNote(note.getId());
                    fileStorage.deleteNoteFile(note.getName());
                    Toast.makeText(MainActivity.this, R.string.note_deleted, Toast.LENGTH_SHORT).show();
                    loadNotes();
                })
                .setNegativeButton(R.string.cancel, null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }
}
