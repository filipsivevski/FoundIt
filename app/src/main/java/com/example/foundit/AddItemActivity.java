package com.example.foundit;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.os.CancellationSignal;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.location.LocationManagerCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.button.MaterialButton;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import android.content.ActivityNotFoundException;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.View;
import android.widget.ImageView;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import java.io.File;

public class AddItemActivity extends AppCompatActivity {

    private final String[] categories = Item.CATEGORIES;

    private EditText etName, etDescription, etDate, etLocation;
    private Spinner spCategory;
    private RadioButton rbLost, rbFound;
    private TextView tvFormTitle, tvCoordinates;
    private MaterialButton btnSubmit;
    private DatabaseHelper db;
    private ImageView ivPhoto;
    private MaterialButton btnAddPhoto;
    private String photoPath = null;
    private double latitude = 0;
    private double longitude = 0;
    private int editingId = -1;


    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {
                        if (hasLocationPermission()) {
                            fetchLocation();
                        } else {
                            Toast.makeText(this, "Location permission denied",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) processPhoto(uri);
            });

    private final ActivityResultLauncher<Uri> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success) processPhoto(cameraFileUri());
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_add_item);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new DatabaseHelper(this);

        tvFormTitle = findViewById(R.id.tvFormTitle);
        etName = findViewById(R.id.etItemName);
        etDescription = findViewById(R.id.etItemDescription);
        etDate = findViewById(R.id.etItemDate);
        etLocation = findViewById(R.id.etItemLocation);
        spCategory = findViewById(R.id.spCategory);
        rbLost = findViewById(R.id.rbLost);
        rbFound = findViewById(R.id.rbFound);
        tvCoordinates = findViewById(R.id.tvCoordinates);
        btnSubmit = findViewById(R.id.btnSubmit);
        MaterialButton btnUseLocation = findViewById(R.id.btnUseLocation);
        ivPhoto = findViewById(R.id.ivPhoto);
        btnAddPhoto = findViewById(R.id.btnAddPhoto);
        btnAddPhoto.setOnClickListener(v -> choosePhotoSource());

        spCategory.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, categories));

        etDate.setText(today());
        etDate.setOnClickListener(v -> showDatePicker());

        editingId = getIntent().getIntExtra("item_id", -1);
        if (editingId != -1) {
            loadItem(editingId);
        }

        btnUseLocation.setOnClickListener(v -> requestLocation());
        findViewById(R.id.btnPickOnMap).setOnClickListener(v -> {
            Intent intent = new Intent(this, PickLocationActivity.class);
            intent.putExtra(PickLocationActivity.EXTRA_LAT, latitude);
            intent.putExtra(PickLocationActivity.EXTRA_LNG, longitude);
            pickLocationLauncher.launch(intent);
        });
        btnSubmit.setOnClickListener(v -> saveItem());
    }


    private String today() {
        return new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(new Date());
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this,
                (picker, year, month, day) -> etDate.setText(
                        String.format(Locale.getDefault(), "%02d.%02d.%d", day, month + 1, year)),
                cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));

        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());

        dialog.show();
    }
    private void choosePhotoSource() {
        String[] options = photoPath == null
                ? new String[]{"Take photo", "Choose from gallery"}
                : new String[]{"Take photo", "Choose from gallery", "Remove photo"};

        new AlertDialog.Builder(this)
                .setTitle("Item photo")
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        try {
                            takePhotoLauncher.launch(cameraFileUri());
                        } catch (ActivityNotFoundException e) {
                            Toast.makeText(this, "No camera app found", Toast.LENGTH_SHORT).show();
                        }
                    } else if (which == 1) {
                        pickPhotoLauncher.launch(new PickVisualMediaRequest.Builder()
                                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                                .build());
                    } else {
                        photoPath = null;
                        showPhoto();
                    }
                })
                .show();
    }

    private Uri cameraFileUri() {
        File file = new File(getCacheDir(), "camera_photo.jpg");
        return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
    }

    private void processPhoto(Uri uri) {
        new Thread(() -> {
            String path = ImageUtils.saveImage(this, uri);
            runOnUiThread(() -> {
                if (path == null) {
                    Toast.makeText(this, "Could not load the photo", Toast.LENGTH_SHORT).show();
                    return;
                }
                photoPath = path;
                showPhoto();
            });
        }).start();
    }

    private void showPhoto() {
        if (photoPath == null) {
            ivPhoto.setVisibility(View.GONE);
            btnAddPhoto.setText("📷 Add photo");
        } else {
            ivPhoto.setImageBitmap(BitmapFactory.decodeFile(photoPath));
            ivPhoto.setVisibility(View.VISIBLE);
            btnAddPhoto.setText("📷 Change photo");
        }
    }


    private void loadItem(int id) {
        Item item = db.getItem(id);
        if (item == null) {
            finish();
            return;
        }
        tvFormTitle.setText("Edit item");
        btnSubmit.setText("Save changes");

        etName.setText(item.getName());
        etDescription.setText(item.getDescription());
        etDate.setText(item.getDate());
        etLocation.setText(item.getLocation());

        if ("LOST".equals(item.getType())) {
            rbLost.setChecked(true);
        } else {
            rbFound.setChecked(true);
        }

        List<String> list = Arrays.asList(categories);
        spCategory.setSelection(Math.max(0, list.indexOf(item.getCategory())));

        latitude = item.getLatitude();
        longitude = item.getLongitude();
        updateCoordinatesText();
        photoPath = item.getPhoto();
        showPhoto();
    }

    private void saveItem() {
        String name = etName.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String date = etDate.getText().toString().trim();
        String location = etLocation.getText().toString().trim();

        if (name.isEmpty()) {
            etName.setError("Name is required");
            return;
        }
        if (location.isEmpty()) {
            etLocation.setError("Location is required");
            return;
        }

        String type = rbLost.isChecked() ? "LOST" : "FOUND";
        String category = spCategory.getSelectedItem().toString();

        if (editingId == -1) {
            String contact = getSharedPreferences("session", MODE_PRIVATE).getString("email", null);
            db.insertItem(new Item(0, name, description, category, date, location,
                    type, photoPath, latitude, longitude, false, contact));
            Toast.makeText(this, "Item saved", Toast.LENGTH_SHORT).show();

        } else {
            Item old = db.getItem(editingId);

            boolean returned = old != null && old.isReturned();
            String contact = old != null ? old.getContact() : null;
            db.updateItem(new Item(editingId, name, description, category, date, location,
                    type, photoPath, latitude, longitude, returned, contact));
            Toast.makeText(this, "Item updated", Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocation() {
        if (hasLocationPermission()) {
            fetchLocation();
        } else {
            locationPermissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }
    private final ActivityResultLauncher<Intent> pickLocationLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            latitude = result.getData()
                                    .getDoubleExtra(PickLocationActivity.EXTRA_LAT, 0);
                            longitude = result.getData()
                                    .getDoubleExtra(PickLocationActivity.EXTRA_LNG, 0);
                            updateCoordinatesText();
                            fillAddress();
                        }
                    });

    @SuppressLint("MissingPermission")
    private void fetchLocation() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        String provider = null;
        if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            provider = LocationManager.GPS_PROVIDER;
        } else if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            provider = LocationManager.NETWORK_PROVIDER;
        }
        if (provider == null) {
            Toast.makeText(this, "Turn on Location in the phone settings",
                    Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(this, "Getting location...", Toast.LENGTH_SHORT).show();
        LocationManagerCompat.getCurrentLocation(lm, provider, new CancellationSignal(),
                ContextCompat.getMainExecutor(this), location -> {
                    if (location == null) {
                        Toast.makeText(this, "Could not get the location. Try again.",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    latitude = location.getLatitude();
                    longitude = location.getLongitude();
                    updateCoordinatesText();
                    fillAddress();
                });
    }

    private void fillAddress() {
        new Thread(() -> {
            String text = null;
            try {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                List<Address> list = geocoder.getFromLocation(latitude, longitude, 1);
                if (list != null && !list.isEmpty()) {
                    text = list.get(0).getAddressLine(0);
                }
            } catch (Exception ignored) {
            }
            if (text == null) {
                text = String.format(Locale.US, "%.5f, %.5f", latitude, longitude);
            }
            final String result = text;
            runOnUiThread(() -> etLocation.setText(result));
        }).start();
    }

    private void updateCoordinatesText() {
        if (latitude == 0 && longitude == 0) {
            tvCoordinates.setText("No GPS location attached");
        } else {
            tvCoordinates.setText(String.format(Locale.US, "📍 GPS: %.5f, %.5f",
                    latitude, longitude));
        }
    }
}