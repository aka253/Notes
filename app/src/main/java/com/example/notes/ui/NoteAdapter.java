package com.example.notes.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.notes.R;
import com.example.notes.model.Note;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    public interface OnNoteActionListener {
        void onEdit(Note note);
        void onTrash(Note note);
        void onRestore(Note note);
        void onDeletePermanently(Note note);
    }

    private final List<Note> notes = new ArrayList<>();
    private final OnNoteActionListener listener;

    public NoteAdapter(OnNoteActionListener listener) {
        this.listener = listener;
    }

    public void setNotes(List<Note> newNotes) {
        this.notes.clear();
        if (newNotes != null) {
            this.notes.addAll(newNotes);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = notes.get(position);
        holder.bind(note, listener);
    }

    @Override
    public int getItemCount() {
        return notes.size();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvName;
        private final TextView tvText;
        private final TextView tvDate;
        private final Button btnEdit;
        private final Button btnRestore;
        private final Button btnTrash;
        private final Button btnDelete;

        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_note_name);
            tvText = itemView.findViewById(R.id.tv_note_text);
            tvDate = itemView.findViewById(R.id.tv_note_date);
            btnEdit = itemView.findViewById(R.id.btn_edit);
            btnRestore = itemView.findViewById(R.id.btn_restore);
            btnTrash = itemView.findViewById(R.id.btn_trash);
            btnDelete = itemView.findViewById(R.id.btn_delete);
        }

        public void bind(Note note, OnNoteActionListener listener) {
            tvName.setText(note.getName());
            tvText.setText(note.getText());

            DateFormat df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);
            tvDate.setText(df.format(new Date(note.getUpdatedAt())));

            if (note.isTrashed()) {
                btnEdit.setVisibility(View.GONE);
                btnTrash.setVisibility(View.GONE);
                btnRestore.setVisibility(View.VISIBLE);
                btnDelete.setVisibility(View.VISIBLE);
            } else {
                btnEdit.setVisibility(View.VISIBLE);
                btnTrash.setVisibility(View.VISIBLE);
                btnRestore.setVisibility(View.GONE);
                btnDelete.setVisibility(View.GONE);
            }

            btnEdit.setOnClickListener(v -> listener.onEdit(note));
            btnTrash.setOnClickListener(v -> listener.onTrash(note));
            btnRestore.setOnClickListener(v -> listener.onRestore(note));
            btnDelete.setOnClickListener(v -> listener.onDeletePermanently(note));
        }
    }
}
