package com.example.agrosmartapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class Register extends AppCompatActivity {

    TextInputEditText editTextUsername, editTextEmail, editTextPhoneNumber, editTextPassword;
    TextInputLayout usernameLayout, emailLayout, phoneNumberLayout, passwordLayout;
    Button buttonReg;
    FirebaseAuth mAuth;
    FirebaseFirestore db;
    TextView textView;

    @Override
    public void onStart() {
        super.onStart();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            Intent intent = new Intent(getApplicationContext(), MainActivity.class);
            startActivity(intent);
            finish();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance(); // Initialize Firestore

        usernameLayout = findViewById(R.id.username_layout);
        emailLayout = findViewById(R.id.email_layout);
        phoneNumberLayout = findViewById(R.id.phone_layout);
        passwordLayout = findViewById(R.id.password_layout);
        editTextUsername = findViewById(R.id.username_input);
        editTextEmail = findViewById(R.id.email_input);
        editTextPhoneNumber = findViewById(R.id.phone_input);
        editTextPassword = findViewById(R.id.password_input);
        buttonReg = findViewById(R.id.signup_button);
        textView = findViewById(R.id.login_here);

        // Apply hint behavior to all input fields
        setupHintBehavior(editTextUsername, usernameLayout, "Enter your username");
        setupHintBehavior(editTextEmail, emailLayout, "Enter your email");
        setupHintBehavior(editTextPhoneNumber, phoneNumberLayout, "Enter your phone number");
        setupHintBehavior(editTextPassword, passwordLayout, "Enter your password");

        textView.setOnClickListener(v -> {
            Intent intent = new Intent(getApplicationContext(), login.class);
            startActivity(intent);
            finish();
        });

        buttonReg.setOnClickListener(v -> {
            String username = editTextUsername.getText().toString().trim();
            String email = editTextEmail.getText().toString().trim();
            String phone = editTextPhoneNumber.getText().toString().trim();
            String password = editTextPassword.getText().toString().trim();

            if (TextUtils.isEmpty(username)) {
                Toast.makeText(Register.this, "Enter Username", Toast.LENGTH_SHORT).show();
                return;
            }

            if (TextUtils.isEmpty(email)) {
                Toast.makeText(Register.this, "Enter Email", Toast.LENGTH_SHORT).show();
                return;
            }

            if (TextUtils.isEmpty(phone)) {
                Toast.makeText(Register.this, "Enter Phone Number", Toast.LENGTH_SHORT).show();
                return;
            }

            if (TextUtils.isEmpty(password)) {
                Toast.makeText(Register.this, "Enter Password", Toast.LENGTH_SHORT).show();
                return;
            }

            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            FirebaseUser user = mAuth.getCurrentUser();
                            if (user != null) {
                                String userId = user.getUid();

                                // Store user details in Firestore
                                Map<String, Object> userData = new HashMap<>();
                                userData.put("username", username);
                                userData.put("email", email);
                                userData.put("phone", phone);
                                userData.put("usersID", getCurrentUsersID());

                                db.collection("users").document(userId)
                                        .set(userData)
                                        .addOnSuccessListener(aVoid -> {
                                            Toast.makeText(Register.this, "Account Created!", Toast.LENGTH_SHORT).show();
                                            Intent intent = new Intent(getApplicationContext(), login.class);
                                            startActivity(intent);
                                            finish();
                                        });
                            }
                        } else {
                            Toast.makeText(Register.this, "Authentication failed.", Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    /** 假设已经有用户登录，可以返回其 usersID */
    private String getCurrentUsersID() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        return (currentUser != null) ? currentUser.getUid() : "";
    }


    // Method to handle both hint behaviors
    private void setupHintBehavior(final TextInputEditText editText, final TextInputLayout textInputLayout, final String hint) {
        editText.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                textInputLayout.setHint(""); // Hide hint on focus
                editText.setPadding(30, 0, 30, 0);
            } else if (editText.getText().toString().isEmpty()) {
                textInputLayout.setHint(hint); // Restore hint if empty
            }
        });

        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) {
                    textInputLayout.setHint(""); // Hide hint when user types
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }
}
