package com.campusbuzz.app;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.campusbuzz.app.model.UserModel;
import com.campusbuzz.app.service.AuthService;
import com.campusbuzz.app.ui.auth.LoginActivity;
import com.campusbuzz.app.ui.organizer.OrganizerDashboardActivity;
import com.campusbuzz.app.ui.student.StudentHomeActivity;

public class MainActivity extends AppCompatActivity {

    private final AuthService authService = new AuthService();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        UserModel currentUser = authService.getCurrentUser();
        if (currentUser == null) {
            goToLogin();
            return;
        }

        authService.fetchUserModel(currentUser.getUid(), new AuthService.Callback<UserModel>() {
            @Override
            public void onResult(UserModel user) {
                if (user == null) {
                    goToLogin();
                    return;
                }
                if (user.isOrganizer()) {
                    goToOrganizerDashboard(user);
                } else {
                    goToStudentHome(user);
                }
            }

            @Override
            public void onError(String error) {
                goToLogin();
            }
        });
    }

    private void goToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    private void goToStudentHome(UserModel user) {
        Intent intent = new Intent(this, StudentHomeActivity.class);
        intent.putExtra("userId", user.getUid());
        intent.putExtra("userName", user.getDisplayName());
        intent.putExtra("userEmail", user.getEmail());
        intent.putExtra("userRole", user.getRole());
        intent.putExtra("userPhoto", user.getPhotoUrl());
        startActivity(intent);
        finish();
    }

    private void goToOrganizerDashboard(UserModel user) {
        Intent intent = new Intent(this, OrganizerDashboardActivity.class);
        intent.putExtra("userId", user.getUid());
        intent.putExtra("userName", user.getDisplayName());
        intent.putExtra("userEmail", user.getEmail());
        intent.putExtra("userRole", user.getRole());
        intent.putExtra("userPhoto", user.getPhotoUrl());
        startActivity(intent);
        finish();
    }
}
