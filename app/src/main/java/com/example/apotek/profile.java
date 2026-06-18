package com.example.apotek;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class profile extends AppCompatActivity {

    // Views
    private TextView tvNama, tvEmail, tvNamaLengkap, tvEmailInfo, tvTelepon, tvAlamat;
    private View btnLogout, rowPassword, rowBantuan, rowSyarat, rowNotifikasi;
    private ImageView btnNotif;

    // Firebase
    private FirebaseAuth auth;
    private FirebaseUser currentUser;
    private DatabaseReference userRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            startActivity(new Intent(this, login.class));
            finish();
            return;
        }

        userRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(currentUser.getUid());

        initViews();
        loadDataUser();
        setClickListeners();
    }

    // inisialisasi
    private void initViews() {
        tvNama        = findViewById(R.id.tvNama);
        tvEmail       = findViewById(R.id.tvEmail);
        tvNamaLengkap = findViewById(R.id.tvNamaLengkap);
        tvEmailInfo   = findViewById(R.id.tvEmailInfo);
        tvTelepon     = findViewById(R.id.tvTelepon);
        tvAlamat      = findViewById(R.id.tvAlamat);
        btnLogout     = findViewById(R.id.btnLogout);
        rowPassword   = findViewById(R.id.rowPassword);
        rowBantuan    = findViewById(R.id.rowBantuan);
        rowSyarat     = findViewById(R.id.rowSyarat);
        rowNotifikasi = findViewById(R.id.rowNotifikasi);
        btnNotif      = findViewById(R.id.btnNotif);
    }

    // load data
    private void loadDataUser() {
        String email = currentUser.getEmail();
        if (email != null) {
            tvEmail.setText(email);
            tvEmailInfo.setText(email);
        }

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                String username = snapshot.child("username").getValue(String.class);
                if (username != null) {
                    tvNama.setText(username);
                    tvNamaLengkap.setText(username);
                }
                String telepon = snapshot.child("telepon").getValue(String.class);
                tvTelepon.setText(telepon != null ? telepon : "Belum diisi");

                String alamat = snapshot.child("alamat").getValue(String.class);
                tvAlamat.setText(alamat != null ? alamat : "Belum diisi");
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(profile.this, "Gagal load profil", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setClickListeners() {

        if (rowNotifikasi != null) {
            rowNotifikasi.setOnClickListener(v ->
                    Toast.makeText(this, "Pengaturan Notifikasi", Toast.LENGTH_SHORT).show());
        }

        if (btnNotif != null) {
            btnNotif.setOnClickListener(v ->
                    startActivity(new Intent(this, TransaksiActivity.class)));
        }

        rowPassword.setOnClickListener(v -> showUbahPasswordDialog());

        rowBantuan.setOnClickListener(v ->
                Toast.makeText(this, "Bantuan", Toast.LENGTH_SHORT).show());
        rowSyarat.setOnClickListener(v ->
                Toast.makeText(this, "Syarat & Ketentuan", Toast.LENGTH_SHORT).show());

        btnLogout.setOnClickListener(v -> showLogoutDialog());

        View navHome = findViewById(R.id.navHome);
        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                Intent i = new Intent(this, MainActivity.class);
                i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(i);
            });
        }

        View navTransaksi = findViewById(R.id.navTransaksi);
        if (navTransaksi != null) {
            navTransaksi.setOnClickListener(v ->
                    startActivity(new Intent(this, TransaksiActivity.class)));
        }
    }

    // ubah password
    private void showUbahPasswordDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.bahpass, null);

        EditText etPasswordLama  = dialogView.findViewById(R.id.etPasswordLama);
        EditText etPasswordBaru  = dialogView.findViewById(R.id.etPasswordBaru);
        EditText etKonfirmasi    = dialogView.findViewById(R.id.etKonfirmasi);
        ImageView btnToggleLama       = dialogView.findViewById(R.id.btnToggleLama);
        ImageView btnToggleBaru       = dialogView.findViewById(R.id.btnToggleBaru);
        ImageView btnToggleKonfirmasi = dialogView.findViewById(R.id.btnToggleKonfirmasi);

        // Toggle show/hide password
        final boolean[] showLama = {false};
        final boolean[] showBaru = {false};
        final boolean[] showKonfirmasi = {false};

        btnToggleLama.setOnClickListener(v -> {
            showLama[0] = !showLama[0];
            etPasswordLama.setInputType(showLama[0]
                    ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            etPasswordLama.setSelection(etPasswordLama.getText().length());
            btnToggleLama.setImageResource(showLama[0] ? R.drawable.mata_terbuka : R.drawable.mata_tertutup);
        });

        btnToggleBaru.setOnClickListener(v -> {
            showBaru[0] = !showBaru[0];
            etPasswordBaru.setInputType(showBaru[0]
                    ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            etPasswordBaru.setSelection(etPasswordBaru.getText().length());
            btnToggleBaru.setImageResource(showBaru[0] ? R.drawable.mata_terbuka : R.drawable.mata_tertutup);
        });

        btnToggleKonfirmasi.setOnClickListener(v -> {
            showKonfirmasi[0] = !showKonfirmasi[0];
            etKonfirmasi.setInputType(showKonfirmasi[0]
                    ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            etKonfirmasi.setSelection(etKonfirmasi.getText().length());
            btnToggleKonfirmasi.setImageResource(showKonfirmasi[0] ? R.drawable.mata_terbuka : R.drawable.mata_tertutup);
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        // Tombol Batal
        dialogView.findViewById(R.id.btnbatal).setOnClickListener(v -> dialog.dismiss());

        // Tombol Simpan
        dialogView.findViewById(R.id.btnsimpan).setOnClickListener(v -> {
            String passLama   = etPasswordLama.getText().toString().trim();
            String passBaru   = etPasswordBaru.getText().toString().trim();
            String konfirmasi = etKonfirmasi.getText().toString().trim();

            if (passLama.isEmpty() || passBaru.isEmpty() || konfirmasi.isEmpty()) {
                Toast.makeText(this, "Semua field wajib diisi", Toast.LENGTH_SHORT).show();
                return;
            }
            if (passBaru.length() < 6) {
                Toast.makeText(this, "Password baru minimal 6 karakter", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!passBaru.equals(konfirmasi)) {
                Toast.makeText(this, "Konfirmasi password tidak cocok", Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            reautentikasiDanGantiPassword(passLama, passBaru);
        });

        dialog.show();
    }

    // autentikasi ganti password
    private void reautentikasiDanGantiPassword(String passLama, String passBaru) {
        String email = currentUser.getEmail();
        if (email == null) return;

        AuthCredential credential = EmailAuthProvider.getCredential(email, passLama);

        currentUser.reauthenticate(credential)
                .addOnSuccessListener(unused ->
                        currentUser.updatePassword(passBaru)
                                .addOnSuccessListener(v ->
                                        Toast.makeText(this, "Password berhasil diubah!", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, "Gagal ubah password: " + e.getMessage(), Toast.LENGTH_LONG).show()))
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Password lama salah!", Toast.LENGTH_SHORT).show());
    }

    // logout
    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("ingin logout dari akun?")
                .setPositiveButton("iya", (dialog, which) -> {
                    auth.signOut();
                    Toast.makeText(this, "Berhasil logout", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(this, login.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Batal", null)
                .show();
    }
}