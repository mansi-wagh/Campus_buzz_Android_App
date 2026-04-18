package com.campusbuzz.app.ui.adapter;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.campusbuzz.app.R;
import com.campusbuzz.app.model.EventModel;
import com.campusbuzz.app.util.CategoryColors;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.ViewHolder> {

    public interface OnEventClickListener {
        void onEventClick(EventModel event);
    }

    private List<EventModel> allEvents = new ArrayList<>();
    private List<EventModel> filteredEvents = new ArrayList<>();
    private final OnEventClickListener listener;
    private String searchQuery = "";
    private String filterCategory;

    public EventAdapter(OnEventClickListener listener) {
        this.listener = listener;
    }

    public void setEvents(List<EventModel> events) {
        this.allEvents = events;
        applyFilter();
    }

    public void setSearch(String query) {
        this.searchQuery = query.toLowerCase().trim();
        applyFilter();
    }

    public void setCategory(String category) {
        this.filterCategory = category;
        applyFilter();
    }

    private void applyFilter() {
        filteredEvents = new ArrayList<>();
        for (EventModel event : allEvents) {
            if (filterCategory != null && !filterCategory.equals(event.getCategory())) {
                continue;
            }
            if (!searchQuery.isEmpty()) {
                boolean matches = event.getTitle().toLowerCase().contains(searchQuery)
                        || event.getVenue().toLowerCase().contains(searchQuery)
                        || event.getDescription().toLowerCase().contains(searchQuery);
                if (!matches) {
                    continue;
                }
            }
            filteredEvents.add(event);
        }
        notifyDataSetChanged();
    }

    public boolean isEmpty() {
        return filteredEvents.isEmpty();
    }

    public EventModel getItem(int position) {
        if (position < 0 || position >= filteredEvents.size()) {
            return null;
        }
        return filteredEvents.get(position);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        EventModel event = filteredEvents.get(position);
        Context context = holder.itemView.getContext();

        holder.tvTitle.setText(event.getTitle());

        SimpleDateFormat formatter = new SimpleDateFormat("EEE, MMM d - h:mm a", Locale.getDefault());
        holder.tvDate.setText(event.getDate() != null ? formatter.format(event.getDate()) : "");
        holder.tvVenue.setText(event.getVenue());

        if (event.getCapacity() > 0) {
            holder.tvRsvp.setText(event.getRsvpCount() + " / " + event.getCapacity() + " going");
        } else {
            holder.tvRsvp.setText(event.getRsvpCount() + " going");
        }

        int categoryColor = CategoryColors.forCategory(context, event.getCategory());
        holder.tvCategory.setText(event.getCategory());
        holder.tvCategory.setTextColor(categoryColor);
        GradientDrawable chipBackground = new GradientDrawable();
        chipBackground.setShape(GradientDrawable.RECTANGLE);
        chipBackground.setCornerRadius(40f);
        chipBackground.setColor(Color.argb(30, Color.red(categoryColor), Color.green(categoryColor), Color.blue(categoryColor)));
        holder.tvCategory.setBackground(chipBackground);

        if (!event.isUpcoming()) {
            holder.tvStatus.setVisibility(View.VISIBLE);
            holder.tvStatus.setText("Past");
            holder.tvStatus.setTextColor(Color.parseColor("#888888"));
        } else if (event.isFull()) {
            holder.tvStatus.setVisibility(View.VISIBLE);
            holder.tvStatus.setText("Full");
            holder.tvStatus.setTextColor(context.getColor(R.color.error));
        } else {
            holder.tvStatus.setVisibility(View.GONE);
        }

        if (event.getPosterUrl() != null && !event.getPosterUrl().isEmpty()) {
            Glide.with(context).load(event.getPosterUrl())
                    .placeholder(R.color.bg_surface)
                    .error(R.color.bg_surface)
                    .centerCrop()
                    .into(holder.imgPoster);
        } else {
            holder.imgPoster.setImageDrawable(null);
            GradientDrawable gradient = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{
                            Color.argb(80, Color.red(categoryColor), Color.green(categoryColor), Color.blue(categoryColor)),
                            Color.argb(30, Color.red(categoryColor), Color.green(categoryColor), Color.blue(categoryColor))
                    }
            );
            holder.imgPoster.setBackground(gradient);
        }

        holder.itemView.setOnClickListener(v -> listener.onEventClick(event));
    }

    @Override
    public int getItemCount() {
        return filteredEvents.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgPoster;
        TextView tvCategory;
        TextView tvStatus;
        TextView tvTitle;
        TextView tvDate;
        TextView tvVenue;
        TextView tvRsvp;

        ViewHolder(View view) {
            super(view);
            imgPoster = view.findViewById(R.id.img_poster);
            tvCategory = view.findViewById(R.id.tv_category);
            tvStatus = view.findViewById(R.id.tv_status);
            tvTitle = view.findViewById(R.id.tv_title);
            tvDate = view.findViewById(R.id.tv_date);
            tvVenue = view.findViewById(R.id.tv_venue);
            tvRsvp = view.findViewById(R.id.tv_rsvp);
        }
    }
}
