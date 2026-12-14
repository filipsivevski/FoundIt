package com.example.foundit;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SearchView;
import java.util.Arrays;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private final ItemFilter filter = new ItemFilter();

    private static final String[] DATE_LABELS = {"Any time", "Last 7 days", "Last 30 days"};
    private static final int[] DATE_DAYS = {0, 7, 30};

    private void refreshCurrent() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (current instanceof Refreshable) {
            ((Refreshable) current).refresh();
        }
        if (getSupportActionBar() != null) {
            getSupportActionBar().setSubtitle(filter.describe());
        }
    }

    private void showFilterDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_filter, null);
        Spinner spCategory = view.findViewById(R.id.spFilterCategory);
        Spinner spDate = view.findViewById(R.id.spFilterDate);

        String[] cats = new String[Item.CATEGORIES.length + 1];
        cats[0] = "All categories";
        System.arraycopy(Item.CATEGORIES, 0, cats, 1, Item.CATEGORIES.length);

        spCategory.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, cats));
        spDate.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, DATE_LABELS));

        spCategory.setSelection(filter.category == null ? 0
                : Math.max(0, Arrays.asList(cats).indexOf(filter.category)));
        for (int i = 0; i < DATE_DAYS.length; i++) {
            if (DATE_DAYS[i] == filter.days) spDate.setSelection(i);
        }

        new AlertDialog.Builder(this)
                .setTitle("Filter items")
                .setView(view)
                .setPositiveButton("Apply", (d, w) -> {
                    int c = spCategory.getSelectedItemPosition();
                    filter.category = (c == 0) ? null : cats[c];
                    filter.days = DATE_DAYS[spDate.getSelectedItemPosition()];
                    refreshCurrent();
                })
                .setNeutralButton("Clear", (d, w) -> {
                    filter.category = null;
                    filter.days = 0;
                    refreshCurrent();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    public ItemFilter getFilter() {
        return filter;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setSupportActionBar(findViewById(R.id.toolbar));

        findViewById(R.id.fabAdd).setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, AddItemActivity.class)));

        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selected = null;
            int id = item.getItemId();

            if (id == R.id.nav_home) {
                selected = new HomeFragment();
            } else if (id == R.id.nav_lost) {
                selected = new LostItemsFragment();
            } else if (id == R.id.nav_found) {
                selected = new FoundItemsFragment();
            } else if (id == R.id.nav_map) {
                selected = new MapFragment();
            }

            if (selected != null) {
                getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, selected)
                        .commit();
            }
            return true;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_menu, menu);

        SearchView searchView = (SearchView) menu.findItem(R.id.action_search).getActionView();
        searchView.setQueryHint("Name, description, place…");
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String text) {
                filter.query = text.trim();
                refreshCurrent();
                return true;
            }
        });
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_filter) {
            showFilterDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}