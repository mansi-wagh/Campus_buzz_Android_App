package com.campusbuzz.app.ui.organizer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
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
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public class OrganizerDashboardActivity extends AppCompatActivity {

    private RecyclerView rvEvents;
    private LinearLayout layoutEmpty;
    private ProgressBar progress;
    private TextView tvOrganizerName;
    private ExtendedFloatingActionButton fabNewEvent;

    private EventAdapter adapter;
    private final EventService eventService = new EventService();
    private final AuthService authService = new AuthService();
    private EventService.Registration listenerReg;
    private UserModel currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_organizer_dashboard);

        currentUser = buildUserFromIntent();

        rvEvents = findViewById(R.id.rv_events);
        layoutEmpty = findViewById(R.id.layout_empty);
        progress = findViewById(R.id.progress);
        tvOrganizerName = findViewById(R.id.tv_organizer_name);
        fabNewEvent = findViewById(R.id.fab_new_event);

        tvOrganizerName.setText(currentUser.getDisplayName());

        adapter = new EventAdapter(this::openEventDetail);
        rvEvents.setLayoutManager(new LinearLayoutManager(this));
        rvEvents.setAdapter(adapter);

        fabNewEvent.setOnClickListener(v -> openCreateEvent());
        findViewById(R.id.btn_signout).setOnClickListener(v -> signOut());

        rvEvents.addOnItemTouchListener(new OrganizerItemTouchListener(this, rvEvents,
                new OrganizerItemTouchListener.OnItemLongClickListener() {
                    @Override
                    public void onLongClick(View view, int position) {
                        EventModel event = adapter.getItem(position);
                        if (event != null) {
                            showDeleteDialog(event);
                        }
                    }
                }));

        loadEvents();
    }

    private void loadEvents() {
        progress.setVisibility(View.VISIBLE);
        if (listenerReg != null) {
            listenerReg.remove();
        }

        listenerReg = eventService.listenOrganizerEvents(currentUser.getUid(),
                new EventService.EventListCallback() {
                    @Override
                    public void onEvents(List<EventModel> events) {
                        progress.setVisibility(View.GONE);
                        adapter.setEvents(events);
                        if (events.isEmpty()) {
                            rvEvents.setVisibility(View.GONE);
                            layoutEmpty.setVisibility(View.VISIBLE);
                        } else {
                            rvEvents.setVisibility(View.VISIBLE);
                            layoutEmpty.setVisibility(View.GONE);
                        }
                    }
                });
    }

    private void openCreateEvent() {
        Intent intent = new Intent(this, CreateEventActivity.class);
        intent.putExtra("userId", currentUser.getUid());
        intent.putExtra("userName", currentUser.getDisplayName());
        intent.putExtra("userEmail", currentUser.getEmail());
        intent.putExtra("userRole", currentUser.getRole());
        startActivity(intent);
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

    public void showDeleteDialog(EventModel event) {
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.delete_event))
                .setMessage("Are you sure you want to delete \"" + event.getTitle() + "\"? This cannot be undone.")
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) ->
                        eventService.deleteEvent(event.getId(), new AuthService.Callback<Void>() {
                            @Override
                            public void onResult(Void result) {
                                Snackbar.make(rvEvents, R.string.event_deleted, Snackbar.LENGTH_SHORT).show();
                            }
                        }))
                .show();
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
