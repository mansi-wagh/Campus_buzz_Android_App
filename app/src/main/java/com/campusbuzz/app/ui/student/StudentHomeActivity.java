package com.campusbuzz.app.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.campusbuzz.app.R;
import com.campusbuzz.app.model.EventModel;
import com.campusbuzz.app.model.UserModel;
import com.campusbuzz.app.service.AuthService;
import com.campusbuzz.app.service.EventService;
import com.campusbuzz.app.ui.adapter.EventAdapter;
import com.campusbuzz.app.ui.auth.LoginActivity;
import com.campusbuzz.app.ui.events.EventDetailActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class StudentHomeActivity extends AppCompatActivity {

    private RecyclerView rvEvents;
    private LinearLayout layoutEmpty;
    private ProgressBar progress;
    private TextView tvGreeting;
    private ChipGroup chipGroupCategory;
    private TextInputEditText etSearch;

    private EventAdapter adapter;
    private final EventService eventService = new EventService();
    private final AuthService authService = new AuthService();
    private EventService.Registration listenerReg;

    private UserModel currentUser;

    private static final String[] CATEGORIES = {
            "Tech", "Music", "Sports", "Art", "Food", "Academic", "Social", "Other"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_student_home);

        currentUser = buildUserFromIntent();

        rvEvents = findViewById(R.id.rv_events);
        layoutEmpty = findViewById(R.id.layout_empty);
        progress = findViewById(R.id.progress);
        tvGreeting = findViewById(R.id.tv_greeting);
        chipGroupCategory = findViewById(R.id.chip_group_category);
        etSearch = findViewById(R.id.et_search);

        tvGreeting.setText("Hi, " + currentUser.getFirstName());

        adapter = new EventAdapter(this::openEventDetail);
        rvEvents.setLayoutManager(new LinearLayoutManager(this));
        rvEvents.setAdapter(adapter);

        buildCategoryChips();

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {
                adapter.setSearch(s.toString());
                updateEmptyState();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.btn_signout).setOnClickListener(v -> signOut());

        loadEvents();
    }

    private void loadEvents() {
        progress.setVisibility(android.view.View.VISIBLE);
        rvEvents.setVisibility(android.view.View.GONE);
        layoutEmpty.setVisibility(android.view.View.GONE);

        if (listenerReg != null) {
            listenerReg.remove();
        }

        listenerReg = eventService.listenAllEvents(new EventService.EventListCallback() {
            @Override
            public void onEvents(List<EventModel> events) {
                progress.setVisibility(android.view.View.GONE);
                adapter.setEvents(events);
                updateEmptyState();
            }

            @Override
            public void onError(String error) {
                progress.setVisibility(android.view.View.GONE);
                layoutEmpty.setVisibility(android.view.View.VISIBLE);
            }
        });
    }

    private void buildCategoryChips() {
        Chip allChip = new Chip(this);
        allChip.setText("All");
        allChip.setCheckable(true);
        allChip.setChecked(true);
        allChip.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                adapter.setCategory(null);
                updateEmptyState();
            }
        });
        chipGroupCategory.addView(allChip);

        for (String category : CATEGORIES) {
            Chip chip = new Chip(this);
            chip.setText(category);
            chip.setCheckable(true);
            chip.setOnCheckedChangeListener((button, checked) -> {
                if (checked) {
                    adapter.setCategory(category);
                    updateEmptyState();
                }
            });
            chipGroupCategory.addView(chip);
        }
    }

    private void updateEmptyState() {
        if (adapter.isEmpty()) {
            rvEvents.setVisibility(android.view.View.GONE);
            layoutEmpty.setVisibility(android.view.View.VISIBLE);
        } else {
            rvEvents.setVisibility(android.view.View.VISIBLE);
            layoutEmpty.setVisibility(android.view.View.GONE);
        }
    }

    private void openEventDetail(EventModel event) {
        Intent intent = new Intent(this, EventDetailActivity.class);
        intent.putExtra("eventId", event.getId());
        intent.putExtra("eventTitle", event.getTitle());
        intent.putExtra("eventDesc", event.getDescription());
        intent.putExtra("eventPoster", event.getPosterUrl());
        intent.putExtra("eventCategory", event.getCategory());
        intent.putExtra("eventVenue", event.getVenue());
        intent.putExtra("eventDate", event.getDate() != null ? event.getDate().getTime() : 0L);
        intent.putExtra("eventCapacity", event.getCapacity());
        intent.putExtra("eventRsvp", event.getRsvpCount());
        intent.putExtra("organizerName", event.getOrganizerName());
        intent.putExtra("userId", currentUser.getUid());
        intent.putExtra("userName", currentUser.getDisplayName());
        intent.putExtra("userEmail", currentUser.getEmail());
        intent.putExtra("userRole", currentUser.getRole());
        startActivity(intent);
    }

    private void signOut() {
        authService.signOut();
        startActivity(new Intent(this, LoginActivity.class));
        finishAffinity();
    }

    private UserModel buildUserFromIntent() {
        String uid = getIntent().getStringExtra("userId");
        String name = getIntent().getStringExtra("userName");
        String email = getIntent().getStringExtra("userEmail");
        String role = getIntent().getStringExtra("userRole");
        String photo = getIntent().getStringExtra("userPhoto");
        return new UserModel(uid, email, name, photo, role, new java.util.Date());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listenerReg != null) {
            listenerReg.remove();
        }
    }
}
