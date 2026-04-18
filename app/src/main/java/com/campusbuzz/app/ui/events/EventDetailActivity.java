package com.campusbuzz.app.ui.events;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.campusbuzz.app.R;
import com.campusbuzz.app.model.EventModel;
import com.campusbuzz.app.model.UserModel;
import com.campusbuzz.app.service.AuthService;
import com.campusbuzz.app.service.EventService;
import com.campusbuzz.app.util.CategoryColors;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class EventDetailActivity extends AppCompatActivity {

    private ImageView imgPoster;
    private TextView tvCategory;
    private TextView tvTitle;
    private TextView tvOrganizer;
    private TextView tvDate;
    private TextView tvTime;
    private TextView tvVenue;
    private TextView tvAttendees;
    private TextView tvDescription;
    private MaterialButton btnRsvp;
    private LinearLayout bottomBar;

    private final EventService eventService = new EventService();
    private EventModel event;
    private UserModel currentUser;
    private boolean rsvped;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_detail);

        event = buildEventFromIntent();
        currentUser = buildUserFromIntent();

        imgPoster = findViewById(R.id.img_poster);
        tvCategory = findViewById(R.id.tv_category);
        tvTitle = findViewById(R.id.tv_title);
        tvOrganizer = findViewById(R.id.tv_organizer);
        tvDate = findViewById(R.id.tv_date);
        tvTime = findViewById(R.id.tv_time);
        tvVenue = findViewById(R.id.tv_venue);
        tvAttendees = findViewById(R.id.tv_attendees);
        tvDescription = findViewById(R.id.tv_description);
        btnRsvp = findViewById(R.id.btn_rsvp);
        bottomBar = findViewById(R.id.bottom_bar);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        populateUI();

        if (currentUser.isStudent()) {
            bottomBar.setVisibility(View.VISIBLE);
            checkRsvpStatus();
            btnRsvp.setOnClickListener(v -> toggleRsvp());
        } else {
            bottomBar.setVisibility(View.GONE);
        }
    }

    private void populateUI() {
        if (event.getPosterUrl() != null && !event.getPosterUrl().isEmpty()) {
            Glide.with(this).load(event.getPosterUrl()).centerCrop().into(imgPoster);
        } else {
            int categoryColor = CategoryColors.forCategory(this, event.getCategory());
            GradientDrawable gradient = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{
                            Color.argb(100, Color.red(categoryColor), Color.green(categoryColor), Color.blue(categoryColor)),
                            Color.argb(30, Color.red(categoryColor), Color.green(categoryColor), Color.blue(categoryColor))
                    }
            );
            imgPoster.setImageDrawable(null);
            imgPoster.setBackground(gradient);
        }

        int categoryColor = CategoryColors.forCategory(this, event.getCategory());
        tvCategory.setText(event.getCategory());
        tvCategory.setTextColor(categoryColor);
        GradientDrawable chipBackground = new GradientDrawable();
        chipBackground.setShape(GradientDrawable.RECTANGLE);
        chipBackground.setCornerRadius(40f);
        chipBackground.setColor(Color.argb(30, Color.red(categoryColor), Color.green(categoryColor), Color.blue(categoryColor)));
        tvCategory.setBackground(chipBackground);

        tvTitle.setText(event.getTitle());
        tvOrganizer.setText("by " + event.getOrganizerName());
        tvDescription.setText(event.getDescription());
        tvVenue.setText(event.getVenue());

        if (event.getDate() != null) {
            SimpleDateFormat dateFormatter = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault());
            SimpleDateFormat timeFormatter = new SimpleDateFormat("h:mm a", Locale.getDefault());
            tvDate.setText(dateFormatter.format(event.getDate()));
            tvTime.setText(timeFormatter.format(event.getDate()));
        }

        if (event.getCapacity() > 0) {
            tvAttendees.setText(event.getRsvpCount() + " / " + event.getCapacity());
        } else {
            tvAttendees.setText(event.getRsvpCount() + " registered");
        }
    }

    private void checkRsvpStatus() {
        eventService.hasRsvped(event.getId(), currentUser.getUid(), new AuthService.Callback<Boolean>() {
            @Override
            public void onResult(Boolean result) {
                rsvped = Boolean.TRUE.equals(result);
                updateRsvpButton();
            }
        });
    }

    private void updateRsvpButton() {
        if (!event.isUpcoming()) {
            btnRsvp.setText(R.string.event_ended);
            btnRsvp.setEnabled(false);
        } else if (event.isFull() && !rsvped) {
            btnRsvp.setText(R.string.event_full);
            btnRsvp.setEnabled(false);
        } else if (rsvped) {
            btnRsvp.setText(R.string.rsvp_cancel);
            btnRsvp.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.success)));
            btnRsvp.setEnabled(true);
        } else {
            btnRsvp.setText(R.string.rsvp_now);
            btnRsvp.setBackgroundTintList(ColorStateList.valueOf(getColor(R.color.primary)));
            btnRsvp.setEnabled(true);
        }
    }

    private void toggleRsvp() {
        btnRsvp.setEnabled(false);
        if (rsvped) {
            eventService.cancelRsvp(event.getId(), currentUser.getUid(), new AuthService.Callback<Void>() {
                @Override
                public void onResult(Void result) {
                    rsvped = false;
                    event = new EventModel(
                            event.getId(),
                            event.getTitle(),
                            event.getDescription(),
                            event.getPosterUrl(),
                            event.getCategory(),
                            event.getVenue(),
                            event.getDate(),
                            event.getCapacity(),
                            Math.max(0, event.getRsvpCount() - 1),
                            event.getOrganizerId(),
                            event.getOrganizerName()
                    );
                    runOnUiThread(() -> {
                        populateUI();
                        updateRsvpButton();
                        Snackbar.make(btnRsvp, R.string.rsvp_cancelled, Snackbar.LENGTH_SHORT).show();
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        btnRsvp.setEnabled(true);
                        Snackbar.make(btnRsvp, error, Snackbar.LENGTH_SHORT).show();
                    });
                }
            });
        } else {
            eventService.rsvp(event.getId(), currentUser.getUid(),
                    currentUser.getDisplayName(), currentUser.getEmail(),
                    new AuthService.Callback<Boolean>() {
                        @Override
                        public void onResult(Boolean success) {
                            runOnUiThread(() -> {
                                if (Boolean.TRUE.equals(success)) {
                                    rsvped = true;
                                    event = new EventModel(
                                            event.getId(),
                                            event.getTitle(),
                                            event.getDescription(),
                                            event.getPosterUrl(),
                                            event.getCategory(),
                                            event.getVenue(),
                                            event.getDate(),
                                            event.getCapacity(),
                                            event.getRsvpCount() + 1,
                                            event.getOrganizerId(),
                                            event.getOrganizerName()
                                    );
                                    populateUI();
                                    updateRsvpButton();
                                    showQrDialog();
                                } else {
                                    btnRsvp.setEnabled(true);
                                    Snackbar.make(btnRsvp, "Event is full!", Snackbar.LENGTH_SHORT).show();
                                }
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUiThread(() -> {
                                btnRsvp.setEnabled(true);
                                Snackbar.make(btnRsvp, error, Snackbar.LENGTH_SHORT).show();
                            });
                        }
                    });
        }
    }

    private void showQrDialog() {
        String qrData = "campusbuzz:rsvp:" + event.getId() + ":" + currentUser.getUid();
        try {
            BarcodeEncoder encoder = new BarcodeEncoder();
            android.graphics.Bitmap bitmap = encoder.encodeBitmap(qrData, BarcodeFormat.QR_CODE, 500, 500);
            ImageView qrView = new ImageView(this);
            qrView.setImageBitmap(bitmap);
            qrView.setPadding(40, 20, 40, 20);

            new AlertDialog.Builder(this)
                    .setTitle(getString(R.string.your_qr_pass))
                    .setMessage(event.getTitle() + "\n\n" + getString(R.string.show_at_venue))
                    .setView(qrView)
                    .setPositiveButton(R.string.close, null)
                    .show();
        } catch (Exception error) {
            Snackbar.make(btnRsvp, "RSVP successful!", Snackbar.LENGTH_LONG).show();
        }
    }

    private EventModel buildEventFromIntent() {
        String id = getIntent().getStringExtra("eventId");
        String title = getIntent().getStringExtra("eventTitle");
        String description = getIntent().getStringExtra("eventDesc");
        String poster = getIntent().getStringExtra("eventPoster");
        String category = getIntent().getStringExtra("eventCategory");
        String venue = getIntent().getStringExtra("eventVenue");
        long dateMs = getIntent().getLongExtra("eventDate", 0L);
        int capacity = getIntent().getIntExtra("eventCapacity", 0);
        int rsvpCount = getIntent().getIntExtra("eventRsvp", 0);
        String organizerName = getIntent().getStringExtra("organizerName");
        Date date = dateMs > 0 ? new Date(dateMs) : new Date();
        return new EventModel(id, title, description, poster, category, venue, date,
                capacity, rsvpCount, "", organizerName);
    }

    private UserModel buildUserFromIntent() {
        String uid = getIntent().getStringExtra("userId");
        String name = getIntent().getStringExtra("userName");
        String email = getIntent().getStringExtra("userEmail");
        String role = getIntent().getStringExtra("userRole");
        return new UserModel(uid, email, name, null, role, new Date());
    }
}
