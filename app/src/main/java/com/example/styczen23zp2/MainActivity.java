package com.example.styczen23zp2;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "NotesPrefs";
    private static final String KEY_NOTES_JSON = "notes_json";

    private static class NoteEntry {
        String text;
        boolean completed;

        NoteEntry(String text, boolean completed) {
            this.text = text;
            this.completed = completed;
        }
    }

    private final List<NoteEntry> notesList = new ArrayList<>();
    private ArrayAdapter<NoteEntry> notesAdapter;

    private EditText etNewNote;
    private TextView tvNotesCounter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etNewNote = findViewById(R.id.etNewNote);
        Button btnAddNote = findViewById(R.id.btnAddNote);
        ListView lvNotes = findViewById(R.id.lvNotes);
        Button btnClearCompleted = findViewById(R.id.btnClearCompleted);
        tvNotesCounter = findViewById(R.id.tvNotesCounter);

        loadNotesFromPreferences();

        notesAdapter = new ArrayAdapter<NoteEntry>(this, android.R.layout.simple_list_item_1, notesList) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView rowView = (TextView) super.getView(position, convertView, parent);
                NoteEntry item = getItem(position);
                if (item != null) {
                    rowView.setText(item.text);
                    if (item.completed) {
                        rowView.setPaintFlags(rowView.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                        rowView.setAlpha(0.55f);
                    } else {
                        rowView.setPaintFlags(rowView.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
                        rowView.setAlpha(1.0f);
                    }
                }
                return rowView;
            }
        };

        lvNotes.setAdapter(notesAdapter);
        updateCounter();

        btnAddNote.setOnClickListener(v -> addNoteFromInput());

        lvNotes.setOnItemClickListener((parent, view, position, id) -> {
            NoteEntry clicked = notesList.get(position);
            clicked.completed = !clicked.completed;
            notesAdapter.notifyDataSetChanged();
            saveNotesToPreferences();
            updateCounter();
        });

        lvNotes.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDeleteNote(position);
            return true;
        });

        btnClearCompleted.setOnClickListener(v -> clearCompletedNotes());
    }

    private void addNoteFromInput() {
        String noteText = etNewNote.getText().toString().trim();
        if (noteText.isEmpty()) {
            return;
        }
        notesList.add(new NoteEntry(noteText, false));
        notesAdapter.notifyDataSetChanged();
        saveNotesToPreferences();
        updateCounter();
        etNewNote.setText("");
    }

    private void confirmDeleteNote(int position) {
        NoteEntry target = notesList.get(position);
        new AlertDialog.Builder(this)
                .setTitle("Usuń notatkę")
                .setMessage("Czy usunąć: \"" + target.text + "\"?")
                .setPositiveButton("Usuń", (dialog, which) -> {
                    notesList.remove(position);
                    notesAdapter.notifyDataSetChanged();
                    saveNotesToPreferences();
                    updateCounter();
                })
                .setNegativeButton("Anuluj", null)
                .show();
    }

    private void clearCompletedNotes() {
        int removedCount = 0;
        for (int i = notesList.size() - 1; i >= 0; i--) {
            if (notesList.get(i).completed) {
                notesList.remove(i);
                removedCount++;
            }
        }
        if (removedCount > 0) {
            notesAdapter.notifyDataSetChanged();
            saveNotesToPreferences();
            updateCounter();
            Toast.makeText(this, "Usunięto zrobione notatki: " + removedCount, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Brak zaznaczonych notatek", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateCounter() {
        int completed = 0;
        for (NoteEntry entry : notesList) {
            if (entry.completed) {
                completed++;
            }
        }
        tvNotesCounter.setText("Notatki: " + notesList.size() + " (zrobione: " + completed + ")");
    }

    private void saveNotesToPreferences() {
        JSONArray array = new JSONArray();
        for (NoteEntry entry : notesList) {
            JSONObject obj = new JSONObject();
            try {
                obj.put("text", entry.text);
                obj.put("completed", entry.completed);
                array.put(obj);
            } catch (JSONException ignored) {
            }
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(KEY_NOTES_JSON, array.toString()).apply();
    }

    private void loadNotesFromPreferences() {
        notesList.clear();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedJson = prefs.getString(KEY_NOTES_JSON, null);

        if (savedJson != null) {
            try {
                JSONArray array = new JSONArray(savedJson);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);
                    String text = obj.optString("text", "");
                    boolean completed = obj.optBoolean("completed", false);
                    if (!text.isEmpty()) {
                        notesList.add(new NoteEntry(text, completed));
                    }
                }
                return;
            } catch (JSONException ignored) {
            }
        }

        notesList.add(new NoteEntry("Zakupy: chleb, masło, ser", false));
        notesList.add(new NoteEntry("Do zrobienia: obiad, umyć podłogi", false));
        notesList.add(new NoteEntry("weekend: kino, spacer z psem", false));
    }
}