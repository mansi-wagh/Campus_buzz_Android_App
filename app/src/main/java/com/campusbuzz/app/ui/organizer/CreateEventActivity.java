package com.campusbuzz.app.ui.organizer;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.campusbuzz.app.R;
import com.campusbuzz.app.model.EventModel;
import com.campusbuzz.app.model.UserModel;
import com.campusbuzz.app.service.AuthService;
import com.campusbuzz.app.service.EventService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class CreateEventActivity extends AppCompatActivity {

    private TextInputLayout tilTitle;
    private TextInputLayout tilDesc;
    private TextInputLayout tilVenue;
    private TextInputLayout tilCapacity;
    private TextInputEditText etTitle;
    private TextInputEditText etDesc;
    private TextInputEditText etVenue;
    private TextInputEditText etCapacity;
    private AutoCompleteTextView spinnerCategory;
    private TextView tvDate;
    private LinearLayout btnPickDate;
    private MaterialButton btnCreate;
    private View errorBanner;
    private TextView tvError;
    private ImageView imgPosterPreview;
    private View posterPlaceholder;

    private Calendar selectedDate = Calendar.getInstance();
    private Uri posterUri;
    private String selectedCategory = "Other";

    private final EventService eventService = new EventService();
    private UserModel currentUser;

    private static final String[] CATEGORIES = {
            "Tech", "Music", "Sports", "Art", "Food", "Academic", "Social", "Other"
    };

    private final ActivityResultLauncher<String> imagePicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    posterUri = uri;
                    imgPosterPreview.setVisibility(View.VISIBLE);
                    posterPlaceholder.setVisibility(View.GONE);
                    Glide.with(this).load(uri).centerCrop().into(imgPosterPreview);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_event);

        currentUser = buildUserFromIntent();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        tilTitle = findViewById(R.id.til_title);
        tilDesc = findViewById(R.id.til_desc);
        tilVenue = findViewById(R.id.til_venue);
        tilCapacity = findViewById(R.id.til_capacity);
        etTitle = findViewById(R.id.et_title);
        etDesc = findViewById(R.id.et_desc);
        etVenue = findViewById(R.id.et_venue);
        etCapacity = findViewById(R.id.et_capacity);
        spinnerCategory = findViewById(R.id.spinner_category);
        tvDate = findViewById(R.id.tv_date);
        btnPickDate = findViewById(R.id.btn_pick_date);
        btnCreate = findViewById(R.id.btn_create);
        errorBanner = findViewById(R.id.error_banner);
        tvError = findViewById(R.id.tv_error);
        imgPosterPreview = findViewById(R.id.img_poster_preview);
        posterPlaceholder = findViewById(R.id.poster_placeholder);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, CATEGORIES);
        spinnerCategory.setAdapter(categoryAdapter);
        spinnerCategory.setText("Other", false);
        spinnerCategory.setOnItemClickListener((parent, view, position, id) ->
                selectedCategory = CATEGORIES[position]);

        selectedDate.add(Calendar.DAY_OF_YEAR, 1);
        updateDateDisplay();
        btnPickDate.setOnClickListener(v -> pickDate());

        findViewById(R.id.poster_picker).setOnClickListener(v -> imagePicker.launch("image/*"));
        btnCreate.setOnClickListener(v -> createEvent());
    }

    private void pickDate() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate.set(year, month, dayOfMonth);
                    TimePickerDialog timePickerDialog = new TimePickerDialog(this,
                            (timeView, hourOfDay, minute) -> {
                                selectedDate.set(Calendar.HOUR_OF_DAY, hourOfDay);
                                selectedDate.set(Calendar.MINUTE, minute);
                                updateDateDisplay();
                            },
                            selectedDate.get(Calendar.HOUR_OF_DAY),
                            selectedDate.get(Calendar.MINUTE),
                            false);
                    timePickerDialog.show();
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis());
        datePickerDialog.show();
    }

    private void updateDateDisplay() {
        SimpleDateFormat formatter = new SimpleDateFormat("EEE, MMM d, yyyy - h:mm a", Locale.getDefault());
        tvDate.setText(formatter.format(selectedDate.getTime()));
    }

    private void createEvent() {
        String title = getText(etTitle);
        String description = getText(etDesc);
        String venue = getText(etVenue);
        String capacityValue = getText(etCapacity);

        if (title.isEmpty()) {
            tilTitle.setError("Title required");
            return;
        }
        if (description.isEmpty()) {
            tilDesc.setError("Description required");
            return;
        }
        if (venue.isEmpty()) {
            tilVenue.setError("Venue required");
            return;
        }

        tilTitle.setError(null);
        tilDesc.setError(null);
        tilVenue.setError(null);
        setLoading(true);
        hideError();

        int capacity;
        try {
            capacity = capacityValue.isEmpty() ? 0 : Integer.parseInt(capacityValue);
        } catch (NumberFormatException error) {
            setLoading(false);
            showError("Capacity must be a valid number.");
            return;
        }

        Date date = selectedDate.getTime();
        EventModel event = new EventModel(
                "",
                title,
                description,
                null,
                selectedCategory,
                venue,
                date,
                capacity,
                0,
                currentUser.getUid(),
                currentUser.getDisplayName()
        );

        eventService.createEvent(event, new AuthService.Callback<String>() {
            @Override
            public void onResult(String eventId) {
                if (posterUri != null) {
                    eventService.uploadPoster(eventId, posterUri, new AuthService.Callback<String>() {
                        @Override
                        public void onResult(String url) {
                            eventService.updatePosterUrl(eventId, url, new AuthService.Callback<Void>() {
                                @Override
                                public void onResult(Void result) {
                                    onDone();
                                }

                                @Override
                                public void onError(String error) {
                                    onDone();
                                }
                            });
                        }

                        @Override
                        public void onError(String error) {
                            onDone();
                        }
                    });
                } else {
                    onDone();
                }
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    setLoading(false);
                    showError(error);
                });
            }
        });
    }

    private void onDone() {
        runOnUiThread(() -> {
            setLoading(false);
            Snackbar.make(btnCreate, R.string.event_created, Snackbar.LENGTH_SHORT).show();
            finish();
        });
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }

    private void setLoading(boolean loading) {
        btnCreate.setEnabled(!loading);
        btnCreate.setText(loading ? "Creating..." : getString(R.string.create_event));
    }

    private void showError(String message) {
        errorBanner.setVisibility(View.VISIBLE);
        tvError.setText(message);
    }

    private void hideError() {
        errorBanner.setVisibility(View.GONE);
    }

    private UserModel buildUserFromIntent() {
        String uid = getIntent().getStringExtra("userId");
        String name = getIntent().getStringExtra("userName");
        String email = getIntent().getStringExtra("userEmail");
        String role = getIntent().getStringExtra("userRole");
        return new UserModel(uid, email, name, null, role, new java.util.Date());
    }
}
