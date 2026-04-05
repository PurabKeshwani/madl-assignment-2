// FILE: app/src/main/java/com/example/madassignment2/MainActivity.java
package com.example.madassignment2;

import android.Manifest;
import android.animation.StateListAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.google.android.material.snackbar.Snackbar;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private EditText etTitle, etDescription;
    private ImageView ivPreview;
    private Button btnCaptureImage, btnSelectImage, btnSaveNote, btnViewNotes;
    private CheckBox cbReminder;

    private static final int REQUEST_CAMERA_PERMISSION = 200;
    private static final int REQUEST_STORAGE_PERMISSION = 201;
    private static final int REQUEST_IMAGE_CAPTURE = 101;
    private static final int REQUEST_IMAGE_PICK = 102;

    private String currentImagePath = null;
    private NotesDatabaseHelper dbHelper;

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private float accelValue, accelLast, shake;
    private long lastShakeTime = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupClickAnimations();
        dbHelper = new NotesDatabaseHelper(this);
        
        setupWorker();

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if(sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            accelValue = SensorManager.GRAVITY_EARTH;
            accelLast = SensorManager.GRAVITY_EARTH;
            shake = 0.00f;
        }

        btnCaptureImage.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
            } else {
                dispatchTakePictureIntent();
            }
        });

        btnSelectImage.setOnClickListener(v -> {
            String readPerm = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ? 
                    Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE;
            if (ContextCompat.checkSelfPermission(this, readPerm) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{readPerm}, REQUEST_STORAGE_PERMISSION);
            } else {
                dispatchPickPictureIntent();
            }
        });

        btnSaveNote.setOnClickListener(v -> saveNote());
        
        btnViewNotes.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, NotesListActivity.class));
        });
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 104);
            }
        }
    }

    private void initViews() {
        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        ivPreview = findViewById(R.id.ivPreview);
        btnCaptureImage = findViewById(R.id.btnCaptureImage);
        btnSelectImage = findViewById(R.id.btnSelectImage);
        btnSaveNote = findViewById(R.id.btnSaveNote);
        btnViewNotes = findViewById(R.id.btnViewNotes);
        cbReminder = findViewById(R.id.cbReminder);
    }
    
    private void setupWorker() {
        androidx.work.OneTimeWorkRequest request = new androidx.work.OneTimeWorkRequest.Builder(NotesReminderWorker.class)
                .setInitialDelay(1, java.util.concurrent.TimeUnit.MINUTES)
                .build();
        WorkManager.getInstance(this).enqueueUniqueWork(
                "notes_reminder_1_min",
                androidx.work.ExistingWorkPolicy.KEEP,
                request
        );
    }

    private void setupClickAnimations() {
        View.OnTouchListener touchListener = (v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().translationX(6f).translationY(6f).setDuration(50).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().translationX(0f).translationY(0f).setDuration(50).start();
                    break;
            }
            return false;
        };
        btnCaptureImage.setOnTouchListener(touchListener);
        btnSelectImage.setOnTouchListener(touchListener);
        btnSaveNote.setOnTouchListener(touchListener);
        btnViewNotes.setOnTouchListener(touchListener);
    }

    private void dispatchTakePictureIntent() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE);
        }
    }

    private void dispatchPickPictureIntent() {
        Intent pickPhoto = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(pickPhoto, REQUEST_IMAGE_PICK);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            Bitmap bitmap = null;
            if (requestCode == REQUEST_IMAGE_CAPTURE) {
                Bundle extras = data.getExtras();
                bitmap = (Bitmap) extras.get("data");
            } else if (requestCode == REQUEST_IMAGE_PICK) {
                Uri selectedImage = data.getData();
                try {
                    InputStream imageStream = getContentResolver().openInputStream(selectedImage);
                    bitmap = BitmapFactory.decodeStream(imageStream);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
            if (bitmap != null) {
                currentImagePath = saveImageToInternalStorage(bitmap);
                ivPreview.setImageBitmap(bitmap);
                ivPreview.setVisibility(View.VISIBLE);
            }
        }
    }

    private String saveImageToInternalStorage(Bitmap bitmap) {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + ".jpg";
        File directory = getFilesDir();
        File file = new File(directory, imageFileName);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return file.getAbsolutePath();
    }

    private void saveNote() {
        String title = etTitle.getText().toString().trim();
        String desc = etDescription.getText().toString().trim();

        if (title.isEmpty() || desc.isEmpty()) {
            Toast.makeText(this, "Title and Description cannot be empty", Toast.LENGTH_SHORT).show();
            return;
        }

        String date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        int reminderFlag = cbReminder.isChecked() ? 1 : 0;

        dbHelper.insertNote(title, desc, currentImagePath, date, reminderFlag);

        Snackbar snackbar = Snackbar.make(findViewById(android.R.id.content), "NOTE SAVED", Snackbar.LENGTH_LONG);
        View snackbarView = snackbar.getView();
        snackbarView.setBackgroundColor(0xFF111111);
        Snackbar.SnackbarLayout layout = (Snackbar.SnackbarLayout) snackbar.getView();
        android.widget.TextView textView = layout.findViewById(com.google.android.material.R.id.snackbar_text);
        if(textView!=null) {
            textView.setTextColor(0xFFF5A623);
            textView.setTypeface(android.graphics.Typeface.MONOSPACE);
            textView.setTextSize(14f);
        }
        snackbar.show();

        etTitle.setText("");
        etDescription.setText("");
        cbReminder.setChecked(false);
        ivPreview.setVisibility(View.GONE);
        currentImagePath = null;
    }

    @Override
    protected void onResume() {
        super.onResume();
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
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
