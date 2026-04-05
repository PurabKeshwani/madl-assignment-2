// FILE: app/src/main/java/com/example/madassignment2/NoteAdapter.java
package com.example.madassignment2;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    private Context context;
    private List<Note> noteList;
    private NotesDatabaseHelper dbHelper;

    public NoteAdapter(Context context, List<Note> noteList) {
        this.context = context;
        this.noteList = noteList;
        this.dbHelper = new NotesDatabaseHelper(context);
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = noteList.get(position);

        holder.tvTitle.setText(note.getTitle());
        holder.tvDate.setText(note.getDate());
        holder.tvDesc.setText(note.getDescription());

        if (note.getImagePath() != null && !note.getImagePath().isEmpty()) {
            Bitmap bitmap = BitmapFactory.decodeFile(note.getImagePath());
            if (bitmap != null) {
                holder.ivThumb.setImageBitmap(bitmap);
                holder.ivThumb.setVisibility(View.VISIBLE);
            } else {
                holder.ivThumb.setVisibility(View.GONE);
            }
        } else {
            holder.ivThumb.setVisibility(View.GONE);
        }

        if (note.getReminderFlag() == 1) {
            holder.tvReminder.setVisibility(View.VISIBLE);
        } else {
            holder.tvReminder.setVisibility(View.GONE);
        }

        holder.btnDelete.setOnClickListener(v -> {
            dbHelper.deleteNote(note.getId());
            noteList.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, noteList.size());
            if(context instanceof NotesListActivity) {
                ((NotesListActivity)context).updateBadgeCount();
            }
        });
    }

    @Override
    public int getItemCount() {
        return noteList.size();
    }

    public static class NoteViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDate, tvDesc, tvReminder;
        ImageView ivThumb;
        Button btnDelete;

        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvNoteTitle);
            tvDate = itemView.findViewById(R.id.tvNoteDate);
            tvDesc = itemView.findViewById(R.id.tvNoteDesc);
            tvReminder = itemView.findViewById(R.id.tvReminderBadge);
            ivThumb = itemView.findViewById(R.id.ivNoteThumb);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
