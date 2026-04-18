package com.campusbuzz.app.service;

import com.campusbuzz.app.CampusBuzzApp;
import com.campusbuzz.app.model.UserModel;

public class AuthService {
    private final LocalStore store = LocalStore.getInstance(CampusBuzzApp.getAppContext());

    public UserModel getCurrentUser() {
        return store.getCurrentUser();
    }

    public boolean isLoggedIn() {
        return getCurrentUser() != null;
    }

    public void fetchUserModel(String uid, Callback<UserModel> callback) {
        UserModel user = store.getUserById(uid);
        if (user == null) {
            callback.onError("User not found.");
            return;
        }
        callback.onResult(user);
    }

    public void signUpWithEmail(String email, String password,
                                String displayName, String role,
                                Callback<UserModel> callback) {
        if (email == null || email.trim().isEmpty()) {
            callback.onError("Email is required.");
            return;
        }
        if (displayName == null || displayName.trim().isEmpty()) {
            callback.onError("Name is required.");
            return;
        }
        if (password == null || password.length() < 6) {
            callback.onError("Password must be at least 6 characters.");
            return;
        }
        if (store.emailExists(email)) {
            callback.onError("This email is already registered.");
            return;
        }

        callback.onResult(store.createUser(email, password, displayName, role));
    }

    public void signInWithEmail(String email, String password, Callback<UserModel> callback) {
        UserModel user = store.signIn(email, password);
        if (user == null) {
            callback.onError("Incorrect email or password.");
            return;
        }
        callback.onResult(user);
    }

    public void signInWithGoogle(String idToken, String role, Callback<UserModel> callback) {
        callback.onError("Google Sign-In is not configured in this standalone build.");
    }

    public void signOut() {
        store.signOut();
    }

    public static String mapError(String code) {
        if (code == null) return "Something went wrong. Please try again.";
        switch (code) {
            case "ERROR_USER_NOT_FOUND":
            case "user-not-found":
                return "No account found with this email.";
            case "ERROR_WRONG_PASSWORD":
            case "wrong-password":
            case "invalid-credential":
                return "Incorrect password. Try again.";
            case "ERROR_EMAIL_ALREADY_IN_USE":
            case "email-already-in-use":
                return "This email is already registered.";
            case "ERROR_INVALID_EMAIL":
            case "invalid-email":
                return "Please enter a valid email.";
            case "ERROR_WEAK_PASSWORD":
            case "weak-password":
                return "Password must be at least 6 characters.";
            case "ERROR_NETWORK_REQUEST_FAILED":
            case "network-request-failed":
                return "No internet connection.";
            case "ERROR_TOO_MANY_REQUESTS":
            case "too-many-requests":
                return "Too many attempts. Try again later.";
            default:
                return "Something went wrong. Please try again.";
        }
    }

    public interface Callback<T> {
        void onResult(T result);
        default void onError(String error) {}
    }
}
