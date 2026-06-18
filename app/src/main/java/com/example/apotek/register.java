package com.example.apotek;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

public class register extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private ImageView registerHero;

    @Override
    @SuppressLint("ClickableViewAccessibility")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.register);

        mAuth = FirebaseAuth.getInstance();
        registerHero = findViewById(R.id.register_hero);

        // Sembunyikan gambar
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_register), (v, insets) -> {
            boolean keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            registerHero.setVisibility(keyboardVisible ? View.GONE : View.VISIBLE);
            return insets;
        });

        // Inisialisasi View
        EditText Eusername = findViewById(R.id.register_username);
        EditText Eemail = findViewById(R.id.register_email);
        EditText Epassword = findViewById(R.id.register_password);
        EditText EconfirmPassword = findViewById(R.id.register_confirm_password);
        Button Bsubmit = findViewById(R.id.register_submit);
        TextView tvLoginHere = findViewById(R.id.tv_login_here);

        // Listener
        tvLoginHere.setOnClickListener(v -> {
            startActivity(new Intent(register.this, login.class));
            finish();
        });

        // Password Visibility
        Epassword.setOnTouchListener(createToggleListener(Epassword));
        EconfirmPassword.setOnTouchListener(createToggleListener(EconfirmPassword));

        // Submit
        Bsubmit.setOnClickListener(v -> {
            String username = Eusername.getText().toString().trim();
            String email = Eemail.getText().toString().trim();
            String password = Epassword.getText().toString().trim();
            String confirmPassword = EconfirmPassword.getText().toString().trim();

            if (username.isEmpty()) { Eusername.setError("Username wajib diisi"); return; }
            if (email.isEmpty()) { Eemail.setError("Email wajib diisi"); return; }
            if (password.isEmpty()) { Epassword.setError("Password wajib diisi"); return; }
            if (!password.equals(confirmPassword)) {
                EconfirmPassword.setError("Password tidak cocok!");
                EconfirmPassword.requestFocus();
                return;
            }

            mAuth.createUserWithEmailAndPassword(email, password)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            String userId = mAuth.getCurrentUser().getUid();
                            FirebaseDatabase.getInstance().getReference("users")
                                    .child(userId).child("username").setValue(username);

                            Toast.makeText(register.this, "Registrasi Sukses!", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(register.this, login.class));
                            finish();
                        } else {
                            Toast.makeText(register.this, "Gagal: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
        });
    }

    // Helper Method
    private android.view.View.OnTouchListener createToggleListener(EditText editText) {
        return (v, event) -> {
            final int DRAWABLE_END = 2;
            if (event.getAction() == MotionEvent.ACTION_UP) {
                v.performClick();
                if (editText.getCompoundDrawables()[DRAWABLE_END] != null &&
                        event.getRawX() >= (editText.getRight() - editText.getCompoundDrawables()[DRAWABLE_END].getBounds().width())) {
                    int selection = editText.getSelectionEnd();
                    if (editText.getTransformationMethod() instanceof PasswordTransformationMethod) {
                        editText.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                        editText.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.lock_small, 0, R.drawable.mata_tupcil, 0);
                    } else {
                        editText.setTransformationMethod(PasswordTransformationMethod.getInstance());
                        editText.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.lock_small, 0, R.drawable.mata_kecil, 0);
                    }
                    editText.setSelection(selection);
                    return true;
                }
            }
            return false;
        };
    }
}