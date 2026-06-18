package com.example.apotek;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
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

public class TransaksiActivity extends AppCompatActivity {

    private RecyclerView eks_rv_cart;
    private LinearLayout eks_layout_kosong;
    private TextView eks_total;
    private EditText eks_alamat;
    private Spinner eks_sp_metode;
    private Button eks_btn_bayar;
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String uid;
    private CartAdapter adapter;
    private final List<CartItem> cartItems = new ArrayList<>();

    // 1. MODEL DATA
    public static class CartItem {
        String id, nama, harga, kategori;
        int qty, stok;
        CartItem(String id, String nama, String harga, String kategori, int qty, int stok) {
            this.id = id; this.nama = nama; this.harga = harga;
            this.kategori = kategori; this.qty = qty; this.stok = stok;
        }
    }

    // 2. INTERFACE
    public interface OnQtyChanged { void changed(CartItem item, int newQty); }
    public interface OnRemove { void removed(CartItem item); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.cart);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() != null) {
            uid = auth.getCurrentUser().getUid();
        } else {
            Toast.makeText(this, "Sesi tidak ditemukan", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ImageButton eks_btn_back = findViewById(R.id.eks_btn_back);
        if (eks_btn_back != null) {
            eks_btn_back.setOnClickListener(v -> finish());
        }

        eks_rv_cart = findViewById(R.id.eks_rv_cart);
        eks_layout_kosong = findViewById(R.id.eks_layout_kosong);
        eks_total = findViewById(R.id.eks_total);
        eks_alamat = findViewById(R.id.eks_alamat);
        eks_sp_metode = findViewById(R.id.eks_sp_metode);
        eks_btn_bayar = findViewById(R.id.eks_btn_bayar);

        // Setup Spinner
        String[] metode = {"Transfer Bank", "E-Wallet", "Bayar di tempat"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, metode);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        if (eks_sp_metode != null) {
            eks_sp_metode.setAdapter(spinnerAdapter);
        }

        // Init Adapter
        adapter = new CartAdapter(cartItems, this::updateQty, this::removeItem);
        if (eks_rv_cart != null) {
            eks_rv_cart.setLayoutManager(new LinearLayoutManager(this));
            eks_rv_cart.setAdapter(adapter);
        }

        loadCart();

        if (eks_btn_bayar != null) {
            eks_btn_bayar.setOnClickListener(v -> processPayment());
        }
    }

    private void loadCart() {
        db.collection("cart").document(uid).collection("items")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Gagal load keranjang", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    cartItems.clear();
                    if (snapshots != null && !snapshots.isEmpty()) {
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            String id = doc.getId();
                            String nama = doc.getString("nama");
                            String harga = doc.getString("harga");
                            String kategori = doc.getString("kategori");
                            Long qtyLong = doc.getLong("qty");
                            int qty = qtyLong != null ? qtyLong.intValue() : 1;
                            int stok = doc.getLong("stok") != null ? doc.getLong("stok").intValue() : 0;
                            cartItems.add(new CartItem(id, nama, harga, kategori, qty, stok));
                        }
                    }
                    updateUI();
                });
    }

    private void updateUI() {
        if (cartItems.isEmpty()) {
            if (eks_rv_cart != null) eks_rv_cart.setVisibility(View.GONE);
            if (eks_layout_kosong != null) eks_layout_kosong.setVisibility(View.VISIBLE);
            if (eks_total != null) eks_total.setText("Rp 0");
        } else {
            if (eks_rv_cart != null) eks_rv_cart.setVisibility(View.VISIBLE);
            if (eks_layout_kosong != null) eks_layout_kosong.setVisibility(View.GONE);
            if (adapter != null) adapter.notifyDataSetChanged();
            hitungTotal();
        }
    }

    private void hitungTotal() {
        int total = 0;
        for (CartItem item : cartItems) {
            if (item.harga != null) {
                int hargaInt = Integer.parseInt(item.harga.replaceAll("\\D", ""));
                total += hargaInt * item.qty;
            }
        }
        if (eks_total != null) eks_total.setText(formatRupiah(total));
    }

    private void updateQty(CartItem item, int newQty) {
        if (newQty < 1) {
            removeItem(item);
            return;
        }
        if (newQty > item.stok) {
            Toast.makeText(this, "Stok tidak mencukupi", Toast.LENGTH_SHORT).show();
            return;
        }
        db.collection("cart").document(uid).collection("items").document(item.id)
                .update("qty", newQty)
                .addOnFailureListener(e -> Toast.makeText(this, "Gagal update", Toast.LENGTH_SHORT).show());
    }

    private void removeItem(CartItem item) {
        db.collection("cart").document(uid).collection("items").document(item.id)
                .delete()
                .addOnSuccessListener(aVoid -> Toast.makeText(TransaksiActivity.this, item.nama + " dihapus", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Gagal hapus", Toast.LENGTH_SHORT).show());
    }

    private void processPayment() {
        if (eks_alamat == null || eks_sp_metode == null || eks_total == null) return;

        String alamat = eks_alamat.getText().toString().trim();
        if (alamat.isEmpty()) {
            eks_alamat.setError("Alamat wajib diisi");
            return;
        }
        if (cartItems.isEmpty()) {
            Toast.makeText(this, "Keranjang kosong", Toast.LENGTH_SHORT).show();
            return;
        }

        String metode = eks_sp_metode.getSelectedItem().toString();
        int total = Integer.parseInt(eks_total.getText().toString().replaceAll("\\D", ""));
        Map<String, Object> transaksi = new HashMap<>();
        transaksi.put("uid", uid);
        transaksi.put("alamat", alamat);
        transaksi.put("metode", metode);
        transaksi.put("total", total);
        transaksi.put("tanggal", FieldValue.serverTimestamp());
        transaksi.put("status", "pending");

        db.collection("transaksi").add(transaksi)
                .addOnSuccessListener(docRef -> {
                    for (CartItem item : cartItems) {
                        // Hapus dari cart
                        db.collection("cart").document(uid).collection("items").document(item.id).delete();
                        // Kurangi stok obat di koleksi "obat"
                        db.collection("obat").document(item.id)
                                .update("stok", FieldValue.increment(-item.qty));
                    }
                    Toast.makeText(TransaksiActivity.this,
                            "Pesanan berhasil! Total: " + formatRupiah(total), Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(TransaksiActivity.this,
                        "Gagal memproses pesanan", Toast.LENGTH_SHORT).show());
    }

    private String formatRupiah(int nominal) {
        return "Rp " + String.format("%,d", nominal).replace(',', '.');
    }
    private static class CartAdapter extends RecyclerView.Adapter<CartAdapter.ViewHolder> {
        private final List<CartItem> list;
        private final OnQtyChanged qtyChanged;
        private final OnRemove removed;

        CartAdapter(List<CartItem> list, OnQtyChanged qtyChanged, OnRemove removed) {
            this.list = list;
            this.qtyChanged = qtyChanged;
            this.removed = removed;
        }

        private int gambar_dari_kategori(String kategori) {
            if (kategori == null) return R.drawable.ic_launcher_foreground;
            switch (kategori.trim().toLowerCase()) {
                case "alcohol":
                case "alkohol":            return R.drawable.alcohol;
                case "betadin":              return R.drawable.betadin;
                case "gel":                  return R.drawable.gel;
                case "hansaplast":           return R.drawable.hansaplast;
                case "kain kasa":
                case "kasa":                 return R.drawable.kasa;
                case "koyo":                 return R.drawable.koyo;
                case "minyak kayu putih":    return R.drawable.minyak_kayuputih;
                case "pil":
                case "vitamin":              return R.drawable.pil;
                default:                     return R.drawable.ic_launcher_foreground;
            }
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
            CartItem item = list.get(pos);
            h.eks_nama.setText(item.nama);
            h.eks_harga.setText(item.harga);
            h.eks_qty.setText(String.valueOf(item.qty));
            h.eks_stok.setText("Stok: " + item.stok);
            h.eks_gambar.setImageResource(gambar_dari_kategori(item.kategori));

            int hargaInt = (item.harga != null) ? Integer.parseInt(item.harga.replaceAll("\\D", "")) : 0;
            int sub = hargaInt * item.qty;
            h.eks_subtotal.setText("Subtotal: Rp " + String.format("%,d", sub).replace(',', '.'));
            if (item.qty >= item.stok) {
                h.eks_btn_plus.setEnabled(false);
                h.eks_btn_plus.setAlpha(0.3f);
            } else {
                h.eks_btn_plus.setEnabled(true);
                h.eks_btn_plus.setAlpha(1.0f);
            }

            h.eks_btn_minus.setOnClickListener(v -> {
                if (item.qty > 1) qtyChanged.changed(item, item.qty - 1);
                else removed.removed(item);
            });

            h.eks_btn_plus.setOnClickListener(v -> {
                if (item.qty < item.stok) {
                    qtyChanged.changed(item, item.qty + 1);
                }
            });

            h.eks_btn_hapus.setOnClickListener(v -> removed.removed(item));
        }

        @Override
        public int getItemCount() { return list.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView eks_nama, eks_harga, eks_stok, eks_qty, eks_subtotal;
            ImageView eks_gambar;
            ImageButton eks_btn_minus, eks_btn_plus, eks_btn_hapus;

            ViewHolder(View v) {
                super(v);
                eks_nama = v.findViewById(R.id.eks_nama);
                eks_harga = v.findViewById(R.id.eks_harga);
                eks_stok = v.findViewById(R.id.eks_stok);
                eks_qty = v.findViewById(R.id.eks_qty);
                eks_subtotal = v.findViewById(R.id.eks_subtotal);
                eks_gambar = v.findViewById(R.id.eks_gambar);
                eks_btn_minus = v.findViewById(R.id.eks_btn_minus);
                eks_btn_plus = v.findViewById(R.id.eks_btn_plus);
                eks_btn_hapus = v.findViewById(R.id.eks_btn_hapus);
            }
        }
    }
}