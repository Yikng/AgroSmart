package com.example.agrosmartapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfilePage extends AppCompatActivity {

    FirebaseAuth mAuth;
    FirebaseFirestore db;
    FirebaseUser user;

    private TextView profileUsername, profileEmail, profilePhone, profilePassword;
    private TextInputEditText editUsername, editEmail, editPhone, editPassword;
    private TextInputLayout usernameInputLayout, emailInputLayout, phoneInputLayout, passwordInputLayout;
    private ImageView editUsernameButton, editEmailButton, editPhoneButton, editPasswordButton, confirmUsernameButton, confirmEmailButton, confirmPhoneButton, confirmPasswordButton;
    ImageView backButton;
    TextView logoutButton, userProfileName, userProfileEmail;

    @Override
    public void onStart() {
        super.onStart();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Intent intent = new Intent(getApplicationContext(), login.class);
            startActivity(intent);
            finish();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile_page);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        user = mAuth.getCurrentUser();

        profileUsername = findViewById(R.id.profile_username_display);
        profileEmail = findViewById(R.id.profile_email_display);
        profilePhone = findViewById(R.id.profile_phone_display);
        profilePassword = findViewById(R.id.profile_password_display);

        editUsername = findViewById(R.id.edit_username);
        editEmail = findViewById(R.id.edit_email);
        editPhone = findViewById(R.id.edit_phone);
        editPassword = findViewById(R.id.edit_password);

        usernameInputLayout = findViewById(R.id.username_input_layout);
        emailInputLayout = findViewById(R.id.email_input_layout);
        phoneInputLayout = findViewById(R.id.phone_input_layout);
        passwordInputLayout = findViewById(R.id.password_input_layout);

        editUsernameButton = findViewById(R.id.edit_username_button);
        editEmailButton = findViewById(R.id.edit_email_button);
        editPhoneButton = findViewById(R.id.edit_phone_button);
        editPasswordButton = findViewById(R.id.edit_password_button);

        confirmUsernameButton = findViewById(R.id.confirm_edit_username);
        confirmEmailButton = findViewById(R.id.confirm_edit_email);
        confirmPhoneButton = findViewById(R.id.confirm_edit_phone);
        confirmPasswordButton = findViewById(R.id.confirm_edit_password);

        userProfileName = findViewById(R.id.profile_username);
        userProfileEmail = findViewById(R.id.profile_user_email);

        backButton = findViewById(R.id.back_button);
        logoutButton = findViewById(R.id.logout_button);

        loadUserProfile();

        // Username Edit
        editUsernameButton.setOnClickListener(v -> enableEdit(profileUsername, usernameInputLayout, editUsername, editUsernameButton,confirmUsernameButton));
        editUsername.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) saveUsername();
        });

        // Email Edit (Re-auth required)
        editEmailButton.setOnClickListener(v -> {showPasswordDialog(password -> {
                reauthenticateUser(password, () -> {
                    enableEdit(profileEmail, emailInputLayout, editEmail, editEmailButton, confirmEmailButton);
                });
            });
        });

        // Phone Edit
        editPhoneButton.setOnClickListener(v -> enableEdit(profilePhone, phoneInputLayout, editPhone, editPhoneButton, confirmPhoneButton));
        editPhone.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) savePhone();
        });

        // Password Edit (Re-auth required)
        editPasswordButton.setOnClickListener(v -> {
            showPasswordDialog(password -> {
                reauthenticateUser(password, () -> {
                    enableEdit(profilePassword, passwordInputLayout, editPassword, editPasswordButton, confirmPasswordButton);
                });
            });
        });

        //Save Changes in Edit Mode if user press Enter KEY
        editUsername.setOnEditorActionListener((v, actionId, event) -> {
            saveUsername();
            return true;
        });
        editEmail.setOnEditorActionListener((v, actionId, event) -> {
            saveEmail();
            return true;
        });
        editPhone.setOnEditorActionListener((v, actionId, event) -> {
            savePhone();
            return true;
        });
        editPassword.setOnEditorActionListener((v, actionId, event) -> {
            savePassword();
            return true;
        });


        //Show Confirm Button only If the original detail is changed
        editUsername.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String currentUsername = editUsername.getText().toString().trim();
                String originalUsername = profileUsername.getText().toString().trim();

                if (!currentUsername.equals(originalUsername)) {
                    confirmUsernameButton.setVisibility(View.VISIBLE); // Show confirm if changed
                } else {
                    confirmUsernameButton.setVisibility(View.GONE); // Hide if unchanged
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        editEmail.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String currentEmail = editEmail.getText().toString().trim();
                String originalEmail = profileEmail.getText().toString().trim();

                if (!currentEmail.equals(originalEmail)) {
                    confirmEmailButton.setVisibility(View.VISIBLE); // Show confirm if changed
                } else {
                    confirmEmailButton.setVisibility(View.GONE); // Hide if unchanged
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        editPhone.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String currentPhone = editPhone.getText().toString().trim();
                String originalPhone = profilePhone.getText().toString().trim();

                if (!currentPhone.equals(originalPhone)) {
                    confirmPhoneButton.setVisibility(View.VISIBLE); // Show confirm if changed
                } else {
                    confirmPhoneButton.setVisibility(View.GONE); // Hide if unchanged
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        editPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String currentEmail = editPassword.getText().toString().trim();
                String originalEmail = profilePassword.getText().toString().trim();

                if (!currentEmail.equals(originalEmail)) {
                    confirmPasswordButton.setVisibility(View.VISIBLE); // Show confirm if changed
                } else {
                    confirmPasswordButton.setVisibility(View.GONE); // Hide if unchanged
                }
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });


        //Back button
        backButton.setOnClickListener(v -> onBackPressed());

        // Logout button
        logoutButton.setOnClickListener(v -> {
            mAuth.signOut();
            Intent intent = new Intent(getApplicationContext(), login.class);
            startActivity(intent);
            finish();
        });
    }

    //Enter Edit mode after pressing Edit button, change the edit button to confirm and cancel button
    private void enableEdit(TextView displayView, TextInputLayout inputLayout, TextInputEditText editText, ImageView editButton, ImageView confirmButton) {
        if (editButton.getTag() == null || editButton.getTag().equals("edit")) {
            // Store original value
            String originalValue = displayView.getText().toString();
            editText.setTag(originalValue);

            // Switch to edit mode
            displayView.setVisibility(View.GONE);
            inputLayout.setVisibility(View.VISIBLE);
            editText.setText(originalValue);

            setupEditBoxBehavior(editUsername, usernameInputLayout);
            setupEditBoxBehavior(editEmail, emailInputLayout);
            setupEditBoxBehavior(editPhone, phoneInputLayout);
            setupEditBoxBehavior(editPassword, passwordInputLayout);

            // Change icon to cancel
            editButton.setImageResource(R.drawable.cancel_icon); // Use your cancel icon
            editButton.setTag("cancel");

            // Add cancel functionality
            editButton.setOnClickListener(v -> cancelEdit(displayView, inputLayout, editText, editButton, confirmButton));

            confirmButton.setOnClickListener(v -> {
                if (editText == editUsername) {
                    saveUsername();
                } else if (editText == editEmail) {
                    saveEmail();
                } else if (editText == editPhone) {
                    savePhone();
                } else if (editText == editPassword) {
                    savePassword();
                }
                confirmButton.setVisibility(View.GONE);
                editButton.setImageResource(R.drawable.edit_icon);
                editButton.setTag("edit");
            });

        }
    }

    //Reset the padding of the edit box once enter edit mode
    private void setupEditBoxBehavior(final TextInputEditText editText, final TextInputLayout textInputLayout) {
        editText.setPadding(30, 0, 30, 0); // Apply padding instantly
    }

    //Cancel the edit process
    private void cancelEdit(TextView displayView, TextInputLayout inputLayout, TextInputEditText editText, ImageView editButton, ImageView confirmButton) {
        // Restore original value
        String originalValue = (String) editText.getTag();
        editText.setText(originalValue);

        // Switch back to display mode
        displayView.setVisibility(View.VISIBLE);
        inputLayout.setVisibility(View.GONE);

        // Change icon back to edit
        confirmButton.setVisibility(View.GONE);
        editButton.setImageResource(R.drawable.edit_icon);
        editButton.setTag("edit");

        // Restore edit functionality
        editButton.setOnClickListener(v -> enableEdit(displayView, inputLayout, editText, editButton, confirmButton));
    }

    //Load the real time detail from fire store
    private void loadUserProfile() {
        if (user != null) {
            String userId = user.getUid();
            DocumentReference docRef = db.collection("users").document(userId);

            docRef.get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    // Load Username
                    String username = documentSnapshot.getString("username");
                    profileUsername.setText(username);
                    userProfileName.setText(username); // Username under profile logo
                    // Load Email
                    String email = documentSnapshot.getString("email"); // Get from Firestore
                    profileEmail.setText(email);
                    userProfileEmail.setText(email); // Email under profile logo
                    // Load Phone Number
                    String phone = documentSnapshot.getString("phone");
                    if (phone != null) {
                        profilePhone.setText(phone);
                    }
                    // Load Password (Optional, usually not stored in Firestore)
                    String password = documentSnapshot.getString("password");
                    if (password != null) {
                        profilePassword.setText(password);
                    }
                }
            });
            // Firebase Authentication email (Fallback in case Firestore doesn't store email)
            if (user.getEmail() != null) {
                userProfileEmail.setText(user.getEmail()); // Email under profile logo
            }
        }
    }

    //Save the edited data and update it to fire store
    private void saveUsername() {
        updateUserField("username", editUsername, profileUsername, usernameInputLayout, "Username Updated");
        resetEditMode(editUsernameButton, confirmUsernameButton, profileUsername, usernameInputLayout);
    }

    private void savePhone() {
        updateUserField("phone", editPhone, profilePhone, phoneInputLayout, "Phone Number Updated");
        loadUserProfile();
        resetEditMode(editPhoneButton, confirmPhoneButton, profilePhone, phoneInputLayout);
    }

    private void saveEmail() {
        String newEmail = editEmail.getText().toString().trim();

        // Update email in Firebase Authentication
        user.verifyBeforeUpdateEmail(newEmail).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                // Update email in Firestore
                db.collection("users").document(user.getUid())
                        .update("email", newEmail)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(this, "Email updated successfully", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(this, ProfilePage.class));
                            loadUserProfile();
                            resetEditMode(editPasswordButton, confirmPasswordButton, profilePassword, passwordInputLayout);
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, "Firestore update failed", Toast.LENGTH_SHORT).show());

                resetEditMode(editPasswordButton, confirmPasswordButton, profilePassword, passwordInputLayout);
            } else {
                Toast.makeText(this, "Failed to update email in Auth", Toast.LENGTH_SHORT).show();
                resetEditMode(editPasswordButton, confirmPasswordButton, profilePassword, passwordInputLayout);
            }
        });
    }


    private void savePassword() {
        String newPassword = editPassword.getText().toString().trim();
        user.updatePassword(newPassword).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                profilePassword.setVisibility(View.VISIBLE);
                passwordInputLayout.setVisibility(View.GONE);
                Toast.makeText(this, "Password updated successfully", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, ProfilePage.class));
                loadUserProfile();
                resetEditMode(editPasswordButton, confirmPasswordButton, profilePassword, passwordInputLayout);
            } else {
                Toast.makeText(this, "Failed to update password", Toast.LENGTH_SHORT).show();
                resetEditMode(editPasswordButton, confirmPasswordButton, profilePassword, passwordInputLayout);
            }
        });
    }

    //Use to load the profile page again in order to display the new details after editing
    private void updateUserField(String field, TextInputEditText editText, TextView profileView, TextInputLayout layout, String successMessage) {
        String newValue = editText.getText().toString().trim();
        db.collection("users").document(user.getUid())
                .update(field, newValue)
                .addOnSuccessListener(aVoid -> updateProfileView(profileView, layout, newValue, successMessage))
                .addOnFailureListener(e -> Toast.makeText(this, "Update Failed", Toast.LENGTH_SHORT).show());
    }

    //Use to retrieve data and display username and email below the fake icon
    private void updateProfileView(TextView profileView, TextInputLayout layout, String newValue, String successMessage) {
        profileView.setText(newValue);
        profileView.setVisibility(View.VISIBLE);
        layout.setVisibility(View.GONE);
        Toast.makeText(this, (successMessage), Toast.LENGTH_SHORT).show();
        loadUserProfile();
    }

    //Show Wrong Password Message if old password entered is incorrect in showPasswordDialog
    private void reauthenticateUser(String currentPassword, Runnable onSuccess) {
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), currentPassword);
        user.reauthenticate(credential).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                onSuccess.run();
            } else {
                Toast.makeText(this,"Wrong password entered", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, ProfilePage.class));
            }
        });
    }

    //Edit password authentication when trying to edit email or password
    private void showPasswordDialog(PasswordCallback callback) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Enter Current Password");

        final TextInputEditText passwordInput = new TextInputEditText(this);
        builder.setView(passwordInput);

        builder.setPositiveButton("Confirm", (dialog, which) -> {
            String enteredPassword = passwordInput.getText().toString().trim();
            if (enteredPassword.isEmpty()) {
                Toast.makeText(this, "Password cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }
            reauthenticateUser(enteredPassword, () -> callback.onPasswordEntered(enteredPassword));
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    //Ensure the confirm and cancel button turn back to edit button
    private void resetEditMode(ImageView editButton, ImageView confirmButton, TextView displayView, TextInputLayout inputLayout) {
        displayView.setVisibility(View.VISIBLE);
        inputLayout.setVisibility(View.GONE);
        confirmButton.setVisibility(View.GONE);
        editButton.setImageResource(R.drawable.edit_icon);
        editButton.setTag("edit");
    }


    //System back button
    public void onBackPressed() {
        super.onBackPressed();
        Intent intent = new Intent(ProfilePage.this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    interface PasswordCallback {
        void onPasswordEntered(String password);
    }
}
