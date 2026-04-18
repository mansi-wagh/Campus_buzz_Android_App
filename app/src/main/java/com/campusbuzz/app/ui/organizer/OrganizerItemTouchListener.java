package com.campusbuzz.app.ui.organizer;

import android.content.Context;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import androidx.recyclerview.widget.RecyclerView;

public class OrganizerItemTouchListener implements RecyclerView.OnItemTouchListener {

    public interface OnItemLongClickListener {
        void onLongClick(View view, int position);
    }

    private final GestureDetector gestureDetector;
    private final OnItemLongClickListener listener;
    private final RecyclerView recyclerView;

    public OrganizerItemTouchListener(Context context, RecyclerView rv,
                                      OnItemLongClickListener listener) {
        this.recyclerView = rv;
        this.listener = listener;
        this.gestureDetector = new GestureDetector(context,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public void onLongPress(MotionEvent e) {
                        View child = rv.findChildViewUnder(e.getX(), e.getY());
                        if (child != null && listener != null) {
                            listener.onLongClick(child, rv.getChildAdapterPosition(child));
                        }
                    }
                });
    }

    @Override
    public boolean onInterceptTouchEvent(RecyclerView rv, MotionEvent e) {
        gestureDetector.onTouchEvent(e);
        return false;
    }

    @Override public void onTouchEvent(RecyclerView rv, MotionEvent e) {}
    @Override public void onRequestDisallowInterceptTouchEvent(boolean b) {}
}
