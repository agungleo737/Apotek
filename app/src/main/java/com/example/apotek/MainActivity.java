package com.example.apotek;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class MainActivity extends AppCompatActivity {

    private FrameLayout btn_cart;
    private EditText input_cari;
    private RecyclerView rv_produk;
    private LinearLayout nav_home, nav_transaksi, nav_profil;
    private LinearLayout layout_not_found; // ← tambahan
    private produk_adapter adapter;
    private final List<obat> list_semua = new ArrayList<>();
    private final List<obat> list_tampil = new ArrayList<>();
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String uid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() != null) {
            uid = auth.getCurrentUser().getUid();
            load_produk();
        } else {
            auth.signInAnonymously().addOnSuccessListener(r -> {
                uid = r.getUser().getUid();
                load_produk();
            }).addOnFailureListener(e -> toast("Login gagal: " + e.getMessage()));
        }

        btn_cart        = findViewById(R.id.eks_layout_cart);
        input_cari      = findViewById(R.id.eks_cari);
        rv_produk       = findViewById(R.id.eks_rv_produk);
        nav_home        = findViewById(R.id.eks_nav_home);
        nav_transaksi   = findViewById(R.id.eks_nav_transaksi);
        nav_profil      = findViewById(R.id.eks_nav_favorit);
        layout_not_found = findViewById(R.id.eks_layout_not_found);

        FrameLayout btn_toko = findViewById(R.id.eks_layout_toko);
        btn_toko.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, tambahobat.class)));

        rv_produk.setLayoutManager(new LinearLayoutManager(this));
        adapter = new produk_adapter(list_tampil, this::klik_favorit, this::klik_cart);
        rv_produk.setAdapter(adapter);

        input_cari.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                filter(s.toString());
            }
        });

        btn_cart.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, FavoriteActivity.class)));
        nav_home.setOnClickListener(v -> toast("Beranda"));
        nav_transaksi.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, TransaksiActivity.class)));
        nav_profil.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, profile.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (uid != null) load_produk();
    }

    private void toast(String msg) { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show(); }

    private void load_produk() {
        db.collection("obat").get().addOnSuccessListener(snap -> {
            list_semua.clear();
            Random rng = new Random();
            for (DocumentSnapshot doc : snap.getDocuments()) {
                String nama      = doc.getString("nama");
                String harga     = doc.getString("harga");
                String deskripsi = doc.getString("deskripsi");
                String kategori  = doc.getString("kategori");
                int stok         = doc.getLong("stok") != null ? doc.getLong("stok").intValue() : 0;
                String rating    = String.format("%.1f", 4.0f + rng.nextFloat());
                list_semua.add(new obat(doc.getId(), nama, harga, deskripsi, kategori, stok, rating, false));
            }
            load_favorit();
        });
    }

    private void load_favorit() {
        db.collection("favorit").document(uid).collection("items").get().addOnSuccessListener(snap -> {
            for (DocumentSnapshot doc : snap.getDocuments()) {
                for (obat o : list_semua) {
                    if (o.id.equals(doc.getId())) { o.favorit = true; break; }
                }
            }
            tampilkan_semua();
        }).addOnFailureListener(e -> tampilkan_semua());
    }

    private void tampilkan_semua() {
        list_tampil.clear();
        list_tampil.addAll(list_semua);
        adapter.notifyDataSetChanged();
        rv_produk.setVisibility(View.VISIBLE);
        layout_not_found.setVisibility(View.GONE);
    }

    private void klik_favorit(obat item, int pos) {
        if (!item.favorit) {
            Map<String, Object> data = new HashMap<>();
            data.put("nama",     item.nama);
            data.put("harga",    item.harga != null ? item.harga : "0");
            data.put("kategori", item.kategori != null ? item.kategori : "");
            data.put("stok",     item.stok);
            db.collection("favorit").document(uid).collection("items").document(item.id).set(data)
                    .addOnSuccessListener(v -> { item.favorit = true; adapter.notifyItemChanged(pos); });
        } else {
            db.collection("favorit").document(uid).collection("items").document(item.id).delete()
                    .addOnSuccessListener(v -> { item.favorit = false; adapter.notifyItemChanged(pos); });
        }
    }

    private void klik_cart(obat item) {
        if (item.stok <= 0) { toast("Stok habis"); return; }
        db.collection("cart").document(uid).collection("items").document(item.id).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        db.collection("cart").document(uid).collection("items").document(item.id)
                                .update("qty", FieldValue.increment(1));
                    } else {
                        Map<String, Object> data = new HashMap<>();
                        data.put("nama",     item.nama);
                        data.put("harga",    item.harga != null ? item.harga : "0");
                        data.put("kategori", item.kategori != null ? item.kategori : "");
                        data.put("stok",     item.stok);
                        data.put("qty",      1);
                        db.collection("cart").document(uid).collection("items").document(item.id).set(data);
                    }
                    toast(item.nama + " ditambahkan ke keranjang");
                });
    }

    private void filter(String query) {
        list_tampil.clear();
        if (query.isEmpty()) {
            list_tampil.addAll(list_semua);
        } else {
            String q = query.toLowerCase();
            for (obat o : list_semua)
                if (o.nama != null && o.nama.toLowerCase().contains(q))
                    list_tampil.add(o);
        }
        adapter.notifyDataSetChanged();

        // show/hide not found
        if (list_tampil.isEmpty() && !query.isEmpty()) {
            rv_produk.setVisibility(View.GONE);
            layout_not_found.setVisibility(View.VISIBLE);
        } else {
            rv_produk.setVisibility(View.VISIBLE);
            layout_not_found.setVisibility(View.GONE);
        }
    }

    public static class obat {
        String id, nama, harga, deskripsi, kategori, rating;
        int stok;
        boolean favorit;
        obat(String id, String nama, String harga, String deskripsi,
             String kategori, int stok, String rating, boolean favorit) {
            this.id = id; this.nama = nama; this.harga = harga;
            this.deskripsi = deskripsi; this.kategori = kategori;
            this.stok = stok; this.rating = rating; this.favorit = favorit;
        }
    }

    interface on_favorit { void klik(obat item, int pos); }
    interface on_cart    { void klik(obat item); }

    private static class produk_adapter extends RecyclerView.Adapter<produk_adapter.vh> {
        private final List<obat> list;
        private final on_favorit cb_favorit;
        private final on_cart cb_cart;

        produk_adapter(List<obat> list, on_favorit cb_favorit, on_cart cb_cart) {
            this.list = list; this.cb_favorit = cb_favorit; this.cb_cart = cb_cart;
        }

        @NonNull @Override
        public vh onCreateViewHolder(@NonNull ViewGroup parent, int viewtype) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_product_card, parent, false);
            return new vh(v);
        }

        @Override
        public void onBindViewHolder(@NonNull vh h, int pos) {
            obat item = list.get(pos);
            h.nama.setText(item.nama != null ? item.nama : "-");
            h.harga.setText(item.harga != null ? "Rp " + item.harga : "Rp 0");
            h.rating_kategori.setText(item.rating + " • " + (item.kategori != null ? item.kategori : "-"));
            h.stok.setText("Stok: " + item.stok);
            h.btn_favorit.setImageResource(item.favorit ? R.drawable.ic_heart_full : R.drawable.ic_heart_empty);
            h.gambar.setImageResource(gambar_dari_kategori(item.kategori));
            h.btn_favorit.setOnClickListener(v -> cb_favorit.klik(item, h.getAdapterPosition()));
            h.btn_cart.setOnClickListener(v -> cb_cart.klik(item));
        }

        private int gambar_dari_kategori(String kategori) {
            if (kategori == null) return R.drawable.ic_launcher_foreground;
            switch (kategori.trim().toLowerCase()) {
                case "alcohol": case "alkohol":       return R.drawable.alcohol;
                case "betadin":                       return R.drawable.betadin;
                case "gel":                           return R.drawable.gel;
                case "hansaplast":                    return R.drawable.hansaplast;
                case "kain kasa": case "kasa":        return R.drawable.kasa;
                case "koyo":                          return R.drawable.koyo;
                case "minyak kayu putih":             return R.drawable.minyak_kayuputih;
                case "pil": case "vitamin":           return R.drawable.pil;
                default:                              return R.drawable.ic_launcher_foreground;
            }
        }

        @Override public int getItemCount() { return list.size(); }

        static class vh extends RecyclerView.ViewHolder {
            TextView nama, harga, rating_kategori, stok;
            ImageView gambar;
            ImageButton btn_favorit, btn_cart;
            vh(View v) {
                super(v);
                nama             = v.findViewById(R.id.eks_nama);
                harga            = v.findViewById(R.id.eks_harga);
                rating_kategori  = v.findViewById(R.id.eks_rating_kategori);
                stok             = v.findViewById(R.id.eks_stok);
                gambar           = v.findViewById(R.id.eks_gambar);
                btn_favorit      = v.findViewById(R.id.eks_btn_favorit);
                btn_cart         = v.findViewById(R.id.eks_btn_cart);
            }
        }
    }
}