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

public class login extends AppCompatActivity {
    private FirebaseAuth mAuth;
    private ImageView imageviewChibi;

    @Override
    @SuppressLint("ClickableViewAccessibility")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.login);

        mAuth = FirebaseAuth.getInstance();
        imageviewChibi = findViewById(R.id.imageview2);

        // Sembunyikan gambar
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_login), (v, insets) -> {
            boolean keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            imageviewChibi.setVisibility(keyboardVisible ? View.GONE : View.VISIBLE);
            return insets;
        });

        // Inisialisasi View
        EditText email = findViewById(R.id.email);
        EditText password = findViewById(R.id.password);
        Button btnLogin = findViewById(R.id.btnlogin);
        TextView tvRegisterHere = findViewById(R.id.tv_register_here);

        // tampil dan sembunyikan password
        password.setOnTouchListener((v, event) -> {
            final int DRAWABLE_END = 2;
            if (event.getAction() == MotionEvent.ACTION_UP) {
                v.performClick();
                if (password.getCompoundDrawables()[DRAWABLE_END] != null &&
                        event.getRawX() >= (password.getRight() - password.getCompoundDrawables()[DRAWABLE_END].getBounds().width())) {

                    int selection = password.getSelectionEnd();
                    if (password.getTransformationMethod() instanceof PasswordTransformationMethod) {
                        password.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                        password.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.lock_small, 0, R.drawable.mata_tupcil, 0);
                    } else {
                        password.setTransformationMethod(PasswordTransformationMethod.getInstance());
                        password.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.lock_small, 0, R.drawable.mata_kecil, 0);
                    }
                    password.setSelection(selection);
                    return true;
                }
            }
            return false;
        });

        // ke register
        tvRegisterHere.setOnClickListener(v -> {
            startActivity(new Intent(login.this, register.class));
        });

        // Login
        btnLogin.setOnClickListener(v -> {
            String inputEmail = email.getText().toString().trim();
            String inputPassword = password.getText().toString().trim();

            if (inputEmail.isEmpty()) {
                email.setError("Email tidak boleh kosong");
                email.requestFocus();
                return;
            }
            if (inputPassword.isEmpty()) {
                password.setError("Password tidak boleh kosong");
                password.requestFocus();
                return;
            }

            mAuth.signInWithEmailAndPassword(inputEmail, inputPassword)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            Toast.makeText(login.this, "Login Berhasil!", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(login.this, MainActivity.class));
                            finish();
                        } else {
                            Toast.makeText(login.this, "Gagal: Email atau Password salah", Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }
}