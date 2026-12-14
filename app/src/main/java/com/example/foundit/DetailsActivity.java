package com.example.foundit;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.ActivityNotFoundException;
import android.net.Uri;
import com.google.android.material.button.MaterialButton;
import java.io.File;
import java.util.Locale;
public class DetailsActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private int itemId;
    private Item item;

    private TextView tvType, tvName, tvCategory, tvLocation, tvCoordinates, tvDate, tvDescription;
    private ImageView ivPhoto;
    private MaterialButton btnReturned, btnEdit, btnDelete, btnContact;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_details);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = new DatabaseHelper(this);

        itemId = getIntent().getIntExtra("item_id", -1);
        if (itemId == -1) {
            finish();
            return;
        }

        ivPhoto = findViewById(R.id.ivDetailPhoto);
        tvType = findViewById(R.id.tvDetailType);
        tvName = findViewById(R.id.tvDetailName);
        tvCategory = findViewById(R.id.tvDetailCategory);
        tvLocation = findViewById(R.id.tvDetailLocation);
        tvCoordinates = findViewById(R.id.tvDetailCoordinates);
        tvDate = findViewById(R.id.tvDetailDate);
        tvDescription = findViewById(R.id.tvDetailDescription);
        btnContact = findViewById(R.id.btnContact);
        btnReturned = findViewById(R.id.btnReturned);
        btnEdit = findViewById(R.id.btnEdit);
        btnDelete = findViewById(R.id.btnDelete);

        btnContact.setOnClickListener(v -> showContact());


        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddItemActivity.class);
            intent.putExtra("item_id", itemId);
            startActivity(intent);
        });


        btnDelete.setOnClickListener(v -> confirmDelete());


        btnReturned.setOnClickListener(v -> {
            boolean newValue = !item.isReturned();
            db.setReturned(itemId, newValue);
            Toast.makeText(this, newValue ? "Marked as returned 🎉" : "Marked as not returned",
                    Toast.LENGTH_SHORT).show();
            loadItem();
        });
    }


    @Override
    protected void onResume() {
        super.onResume();
        loadItem();
    }

    private void loadItem() {
        item = db.getItem(itemId);
        if (item == null) {
            finish();
            return;
        }


        String photo = item.getPhoto();
        if (photo != null && new File(photo).exists()) {
            ivPhoto.setImageBitmap(BitmapFactory.decodeFile(photo));
            ivPhoto.setVisibility(View.VISIBLE);
        } else {
            ivPhoto.setVisibility(View.GONE);
        }


        boolean lost = "LOST".equals(item.getType());
        tvType.setText(lost ? "LOST" : "FOUND");
        tvType.setBackgroundResource(lost ? R.drawable.badge_lost : R.drawable.badge_found);
        tvType.setTextColor(ContextCompat.getColor(this,
                lost ? R.color.lost_text : R.color.found_text));

        tvName.setText(item.getName());
        tvCategory.setText(item.getCategory());
        tvLocation.setText("📍 " + item.getLocation());
        tvDate.setText((lost ? "Lost on " : "Found on ") + item.getDate());

        String desc = item.getDescription();
        tvDescription.setText(desc == null || desc.isEmpty() ? "No description" : desc);

        if (item.hasCoordinates()) {
            tvCoordinates.setText(String.format(Locale.US, "GPS: %.5f, %.5f",
                    item.getLatitude(), item.getLongitude()));
        } else {
            tvCoordinates.setText("No GPS location");
        }

        btnReturned.setText(item.isReturned() ? "Undo: not returned" : "Mark as returned");


        String me = getSharedPreferences("session", MODE_PRIVATE).getString("email", null);
        boolean mine = me != null && me.equals(item.getContact());

        int ownerOnly = mine ? View.VISIBLE : View.GONE;
        btnEdit.setVisibility(ownerOnly);
        btnDelete.setVisibility(ownerOnly);
        btnReturned.setVisibility(ownerOnly);


        btnContact.setVisibility(mine ? View.GONE : View.VISIBLE);
    }
    private void sendEmail(String email) {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + email));
        intent.putExtra(Intent.EXTRA_SUBJECT, "Found It: " + item.getName());
        intent.putExtra(Intent.EXTRA_TEXT,
                "Hi,\n\nI'm writing about the item \"" + item.getName()
                        + "\" you reported on Found It.\n\n");
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No email app installed", Toast.LENGTH_SHORT).show();
        }
    }
    private void showContact() {
        String email = item.getContact();
        if (email == null || email.isEmpty()) {
            Toast.makeText(this, "No contact info for this item", Toast.LENGTH_SHORT).show();
            return;
        }

        String name = db.getUserName(email);
        String shown = (name != null) ? name : email;

        boolean lost = "LOST".equals(item.getType());
        new AlertDialog.Builder(this)
                .setTitle(lost ? "Contact the owner" : "Contact the finder")
                .setMessage("Reported by: " + shown)
                .setPositiveButton("Send email", (d, w) -> sendEmail(email))
                .setNeutralButton("Copy email", (d, w) -> {
                    ClipboardManager cb = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cb.setPrimaryClip(ClipData.newPlainText("email", email));
                    Toast.makeText(this, "Email copied", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete item?")
                .setMessage("\"" + item.getName() + "\" will be permanently removed.")
                .setPositiveButton("Delete", (d, w) -> {
                    if (item.getPhoto() != null) {
                        new File(item.getPhoto()).delete();
                    }
                    db.deleteItem(itemId);
                    Toast.makeText(this, "Item deleted", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}