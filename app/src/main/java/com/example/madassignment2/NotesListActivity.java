// FILE: app/src/main/java/com/example/madassignment2/NotesListActivity.java
package com.example.madassignment2;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class NotesListActivity extends AppCompatActivity implements SensorEventListener {

    private RecyclerView recyclerView;
    private NoteAdapter adapter;
    private NotesDatabaseHelper dbHelper;
    private TextView tvNoteCount;
    private Button btnBack;

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private float accelValue;
    private float accelLast;
    private float shake;
    private long lastShakeTime = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notes_list);

        recyclerView = findViewById(R.id.recyclerViewNotes);
        tvNoteCount = findViewById(R.id.tvNoteCount);
        btnBack = findViewById(R.id.btnBack);

        dbHelper = new NotesDatabaseHelper(this);
        
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        btnBack.setOnClickListener(v -> finish());

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if(sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            accelValue = SensorManager.GRAVITY_EARTH;
            accelLast = SensorManager.GRAVITY_EARTH;
            shake = 0.00f;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotes();
        if(accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if(sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    private void loadNotes() {
        List<Note> notes = dbHelper.getAllNotes();
        adapter = new NoteAdapter(this, notes);
        recyclerView.setAdapter(adapter);
        updateBadgeCount();
    }

    public void updateBadgeCount() {
        int count = dbHelper.getNotesCount();
        tvNoteCount.setText(count + " NOTES");
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];

        accelLast = accelValue;
        accelValue = (float) Math.sqrt((double) (x*x + y*y + z*z));
        float delta = accelValue - accelLast;
        shake = shake * 0.9f + delta; 

        if (shake > 12.0f) {
            long currentTime = System.currentTimeMillis();
            if ((currentTime - lastShakeTime) > 1000) {
                lastShakeTime = currentTime;
                Toast.makeText(this, "Device motion detected", Toast.LENGTH_SHORT).show();
                loadNotes();
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
