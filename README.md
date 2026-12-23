# Notes App

A feature-rich Android note-taking application demonstrating dual-storage persistence (SQLite database and `.txt` plain text files), real-time synchronization, text localization, and full CRUD capabilities with trash management.

---

## 🌟 Key Features

### 📝 1. Full CRUD Operations & Trash Management
* **Create**: Easily add new notes with a custom title and body text.
* **Read & Search**: Filter notes in real time using the search bar by title keyword.
* **Update**: Edit existing note titles, content, or storage preferences.
* **Delete & Trash Bin**:
  * **Soft Delete (Move to Trash)**: Trashes notes from the active list without permanently purging them.
  * **Restore**: Bring trashed notes back to active state.
  * **Permanent Delete**: Completely purges notes from SQLite and removes associated `.txt` files from storage.

---

### 💾 2. Dual Storage System (SQLite & `.txt` Files)
Users have flexible control over how their data is persisted:
* **SQLite Database (`NotesDbHelper`)**:
  * Stores structured metadata: `id`, `name`, `text`, `is_trashed`, and `updated_at`.
  * Optimizes queries for sorting, filtering, and trash status.
* **Text File Storage (`TextFileStorage`)**:
  * Persists notes as `.txt` files inside dedicated app storage (`Notes/` folder).
  * Automatically sanitizes filenames to handle reserved file system characters (`\`, `/`, `:`, `*`, `?`, `"`, `<`, `>`, `|`).
* **Flexible Storage Selection**: When saving a note, users can select whether to save to **SQLite**, **.txt File**, or **Both**.

---

### 🔄 3. Storage Synchronization (`NoteSyncManager`)
* **Bi-directional Sync**: Syncs notes between the SQLite database and local `.txt` files based on modification timestamps (`updated_at` vs. file `lastModified`).
* **Conflict Resolution**:
  * If a file is newer than its database counterpart by >1 second, the DB record is updated.
  * If the database entry is newer, the text file on disk is updated.
  * Missing text files for active database notes are automatically regenerated.
  * File-only notes discovered on disk are imported directly into the database.

---

### 🌐 4. Text Localization & Internationalization
* All UI strings, error messages, dialog prompt texts, action labels, and notification toasts are extracted into `res/values/strings.xml`.
* Prevents hardcoded strings and allows full multi-language support (i18n) via standard Android resource qualifiers.

---

## 🛠️ Summary of Recent Fixes

### 1. Prevent Orphaned Notes on Duplicate Name Overwrite
* **File**: `MainActivity.java` (`showDuplicateNamePrompt`)
* **Issue**: When editing note A and renaming it to match existing note B, selecting **Overwrite** updated note B, but left note A untouched in SQLite and on disk, creating an orphaned note.
* **Fix**: In `showDuplicateNamePrompt()`, if `noteToEdit != null` and `noteToEdit.getId() != existingNote.getId()`, note A is explicitly deleted from both SQLite (`dbHelper.deleteNote`) and file storage (`fileStorage.deleteNoteFile`). Target note storage flags (`saveSqlite` and `saveTxt`) are also respected to keep DB and disk synced.

### 2. Display File-Only Notes in UI & Enforce Duplicate Checks
* **File**: `MainActivity.java` (`loadNotes`, `showNoteEditorDialog`)
* **Issue**: Saving notes with `saveSqlite = false` and `saveTxt = true` caused notes to disappear from the UI list because `loadNotes()` queried only SQLite. Additionally, duplicate name validation was skipped when `saveSqlite` was unchecked.
* **Fix**:
  1. Updated `loadNotes()` to scan `fileStorage.getAllTextFiles()` and merge file-based notes not present in SQLite into the adapter list.
  2. Updated `showNoteEditorDialog()` duplicate check (`nameExists = dbHelper.isNameExists(name, excludeId)`) to run regardless of the `saveSqlite` checkbox state.

---

## 📂 Project Structure

```
app/src/main/java/com/example/notes/
├── MainActivity.java               # Main Activity UI controller & event handlers
├── db/
│   └── NotesDbHelper.java          # SQLite OpenHelper implementation & SQL queries
├── model/
│   └── Note.java                   # Note data model
├── storage/
│   ├── NoteSyncManager.java        # Synchronization logic between DB & Disk
│   └── TextFileStorage.java        # Operations for writing/reading .txt files
└── ui/
    └── NoteAdapter.java            # RecyclerView Adapter for active & trashed notes
```
