package com.campusbuzz.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.campusbuzz.app.R;
import com.campusbuzz.app.model.UserModel;
import com.campusbuzz.app.service.AuthService;
import com.campusbuzz.app.ui.organizer.OrganizerDashboardActivity;
import com.campusbuzz.app.ui.student.StudentHomeActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class SignupActivity extends AppCompatActivity {

    private LinearLayout cardStudent, cardOrganizer;
    private TextInputLayout tilName, tilEmail, tilPassword;
    private TextInputEditText etName, etEmail, etPassword;
    private MaterialButton btnCreate;
    private View errorBanner;
    private TextView tvError, tvGoLogin;

    private String selectedRole = "student";
    private final AuthService authService = new AuthService();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        cardStudent = findViewById(R.id.card_student);
        cardOrganizer = findViewById(R.id.card_organizer);
        tilName = findViewById(R.id.til_name);
        tilEmail = findViewById(R.id.til_email);
        tilPassword = findViewById(R.id.til_password);
        etName = findViewById(R.id.et_name);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);
        btnCreate = findViewById(R.id.btn_create);
        errorBanner = findViewById(R.id.error_banner);
        tvError = findViewById(R.id.tv_error);
        tvGoLogin = findViewById(R.id.tv_go_login);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        cardStudent.setOnClickListener(v -> selectRole("student"));
        cardOrganizer.setOnClickListener(v -> selectRole("organizer"));

        btnCreate.setOnClickListener(v -> signUp());
        etPassword.setOnEditorActionListener((v, id, e) -> { signUp(); return true; });

        setupLoginLink();
    }

    private void selectRole(String role) {
        selectedRole = role;
        boolean isStudent = "student".equals(role);

        cardStudent.setBackgroundResource(isStudent
                ? R.drawable.bg_role_card_selected : R.drawable.bg_role_card);
        cardOrganizer.setBackgroundResource(isStudent
                ? R.drawable.bg_role_card : R.drawable.bg_role_card_selected);

        int activeColor = ContextCompat.getColor(this, R.color.primary);
        int inactiveColor = ContextCompat.getColor(this, R.color.text_grey);

        ((ImageView) cardStudent.getChildAt(0)).setColorFilter(isStudent ? activeColor : inactiveColor);
        ((TextView) cardStudent.getChildAt(1)).setTextColor(isStudent ? activeColor : inactiveColor);
        ((ImageView) cardOrganizer.getChildAt(0)).setColorFilter(!isStudent ? activeColor : inactiveColor);
        ((TextView) cardOrganizer.getChildAt(1)).setTextColor(!isStudent ? activeColor : inactiveColor);
    }

    private void signUp() {
        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (name.isEmpty()) { tilName.setError("Name is required"); return; }
        if (email.isEmpty()) { tilEmail.setError("Email is required"); return; }
        if (!email.contains("@")) { tilEmail.setError("Invalid email"); return; }
        if (password.isEmpty()) { tilPassword.setError("Password is required"); return; }
        if (password.length() < 6) { tilPassword.setError("Minimum 6 characters"); return; }

        tilName.setError(null); tilEmail.setError(null); tilPassword.setError(null);
        setLoading(true); hideError();

        authService.signUpWithEmail(email, password, name, selectedRole,
                new AuthService.Callback<UserModel>() {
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
        Intent intent = user.isOrganizer()
                ? new Intent(this, OrganizerDashboardActivity.class)
                : new Intent(this, StudentHomeActivity.class);
        intent.putExtra("userId", user.getUid());
        intent.putExtra("userName", user.getDisplayName());
        intent.putExtra("userEmail", user.getEmail());
        intent.putExtra("userRole", user.getRole());
        startActivity(intent);
        finishAffinity();
    }

    private void setLoading(boolean loading) {
        btnCreate.setEnabled(!loading);
        btnCreate.setText(loading ? "Creating…" : getString(R.string.sign_up));
    }

    private void showError(String msg) {
        errorBanner.setVisibility(View.VISIBLE);
        tvError.setText(msg);
    }

    private void hideError() { errorBanner.setVisibility(View.GONE); }

    private void setupLoginLink() {
        String full = "Already have an account? Sign In";
        SpannableString ss = new SpannableString(full);
        int start = full.indexOf("Sign In");
        ss.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.primary)),
                start, full.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ss.setSpan(new ClickableSpan() {
            @Override public void onClick(View w) { finish(); }
        }, start, full.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        tvGoLogin.setText(ss);
        tvGoLogin.setMovementMethod(LinkMovementMethod.getInstance());
        tvGoLogin.setHighlightColor(android.graphics.Color.TRANSPARENT);
    }
}
