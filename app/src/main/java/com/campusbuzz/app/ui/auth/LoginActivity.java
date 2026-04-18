package com.campusbuzz.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.campusbuzz.app.MainActivity;
import com.campusbuzz.app.R;
import com.campusbuzz.app.model.UserModel;
import com.campusbuzz.app.service.AuthService;
import com.campusbuzz.app.ui.organizer.OrganizerDashboardActivity;
import com.campusbuzz.app.ui.student.StudentHomeActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnSignIn;
    private View errorBanner;
    private TextView tvError, tvGoSignup;

    private final AuthService authService = new AuthService();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        tilEmail = findViewById(R.id.til_email);
        tilPassword = findViewById(R.id.til_password);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnSignIn = findViewById(R.id.btn_sign_in);
        errorBanner = findViewById(R.id.error_banner);
        tvError = findViewById(R.id.tv_error);
        tvGoSignup = findViewById(R.id.tv_go_signup);

        setupSignupLink();

        btnSignIn.setOnClickListener(v -> signIn());
        etPassword.setOnEditorActionListener((v, actionId, event) -> { signIn(); return true; });
    }

    private void signIn() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        // Validate
        if (email.isEmpty()) { tilEmail.setError("Email is required"); return; }
        if (!email.contains("@")) { tilEmail.setError("Invalid email"); return; }
        if (password.isEmpty()) { tilPassword.setError("Password is required"); return; }
        if (password.length() < 6) { tilPassword.setError("Minimum 6 characters"); return; }

        tilEmail.setError(null); tilPassword.setError(null);
        setLoading(true);
        hideError();

        authService.signInWithEmail(email, password, new AuthService.Callback<UserModel>() {
            @Override
            public void onResult(UserModel user) {
                setLoading(false);
                navigateToHome(user);
            }
            @Override
            public void onError(String error) {
                setLoading(false);
                showError(error);
            }
        });
    }

    private void navigateToHome(UserModel user) {
        Intent intent;
        if (user.isOrganizer()) {
            intent = new Intent(this, OrganizerDashboardActivity.class);
        } else {
            intent = new Intent(this, StudentHomeActivity.class);
        }
        intent.putExtra("userId", user.getUid());
        intent.putExtra("userName", user.getDisplayName());
        intent.putExtra("userEmail", user.getEmail());
        intent.putExtra("userRole", user.getRole());
        intent.putExtra("userPhoto", user.getPhotoUrl());
        startActivity(intent);
        finish();
    }

    private void setLoading(boolean loading) {
        btnSignIn.setEnabled(!loading);
        btnSignIn.setText(loading ? "Signing in…" : getString(R.string.sign_in));
    }

    private void showError(String msg) {
        errorBanner.setVisibility(View.VISIBLE);
        tvError.setText(msg);
    }

    private void hideError() {
        errorBanner.setVisibility(View.GONE);
    }

    private void setupSignupLink() {
        String full = "Don't have an account? Create one";
        SpannableString ss = new SpannableString(full);
        int start = full.indexOf("Create one");
        ss.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.primary)),
                start, full.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ss.setSpan(new ClickableSpan() {
            @Override public void onClick(View widget) {
                startActivity(new Intent(LoginActivity.this, SignupActivity.class));
            }
        }, start, full.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvGoSignup.setText(ss);
        tvGoSignup.setMovementMethod(LinkMovementMethod.getInstance());
        tvGoSignup.setHighlightColor(android.graphics.Color.TRANSPARENT);
    }
}
