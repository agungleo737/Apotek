package com.example.apotek;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.List;

public class FavoriteActivity extends AppCompatActivity {

    private RecyclerView eks_rv_favorit;
    private LinearLayout eks_layout_kosong;
    private FavoriteAdapter adapter;
    private final List<ProductModel> list_favorit = new ArrayList<>();
    private FirebaseFirestore db;
    private String uid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorite);

        eks_rv_favorit = findViewById(R.id.eks_rv_favorit);
        eks_layout_kosong = findViewById(R.id.eks_layout_kosong);
        ImageButton eks_btn_back = findViewById(R.id.eks_btn_back);
        if (eks_btn_back != null) eks_btn_back.setOnClickListener(v -> finish());

        if (eks_rv_favorit != null) {
            eks_rv_favorit.setLayoutManager(new LinearLayoutManager(this));
            adapter = new FavoriteAdapter(list_favorit, this::hapus_favorit);
            eks_rv_favorit.setAdapter(adapter);
        }

        db = FirebaseFirestore.getInstance();
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            uid = auth.getCurrentUser().getUid();
            load_favorit();
        } else {
            Toast.makeText(this, "Sesi tidak ditemukan. Silakan login kembali.", Toast.LENGTH_SHORT).show();
        }
    }

    private void load_favorit() {
        // menyimpan favorit
        db.collection("favorit").document(uid).collection("items")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        Toast.makeText(this, "Gagal memuat favorit", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    list_favorit.clear();
                    if (snapshots != null) {
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            ProductModel item = new ProductModel();
                            item.setId(doc.getId());
                            item.setNama(doc.getString("nama"));
                            String hargaStr = doc.getString("harga");
                            item.setHarga(hargaStr != null ? Integer.parseInt(hargaStr.replaceAll("\\D", "")) : 0);
                            item.setKategori(doc.getString("kategori"));
                            list_favorit.add(item);
                        }
                    }
                    cek_kosong();
                    if (adapter != null) adapter.notifyDataSetChanged();
                });
    }

    private void hapus_favorit(ProductModel item) {
        db.collection("favorit").document(uid).collection("items").document(item.getId())
                .delete()
                .addOnSuccessListener(v -> Toast.makeText(this, item.getNama() + " dihapus dari favorit", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Gagal hapus", Toast.LENGTH_SHORT).show());
    }

    private void cek_kosong() {
        if (eks_layout_kosong == null || eks_rv_favorit == null) return;
        if (list_favorit.isEmpty()) {
            eks_rv_favorit.setVisibility(View.GONE);
            eks_layout_kosong.setVisibility(View.VISIBLE);
        } else {
            eks_rv_favorit.setVisibility(View.VISIBLE);
            eks_layout_kosong.setVisibility(View.GONE);
        }
    }

    interface OnHapusClickListener { void klik(ProductModel item); }

    private static class FavoriteAdapter extends RecyclerView.Adapter<FavoriteAdapter.FavViewHolder> {
        private final List<ProductModel> list;
        private final OnHapusClickListener cb_hapus;

        FavoriteAdapter(List<ProductModel> list, OnHapusClickListener cb_hapus) {
            this.list = list;
            this.cb_hapus = cb_hapus;
        }

        @NonNull
        @Override
        public FavViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.activity_item_favorite, parent, false);
            return new FavViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull FavViewHolder h, int position) {
            ProductModel item = list.get(position);
            h.eks_nama.setText(item.getNama());
            h.eks_harga.setText("Rp " + String.format("%,d", item.getHarga()).replace(',', '.'));
            h.eks_kategori.setText(item.getKategori());
            h.eks_gambar.setImageResource(getGambar(item.getKategori()));
            h.eks_btn_hapus.setOnClickListener(v -> cb_hapus.klik(item));
        }

        private int getGambar(String kategori) {
            if (kategori == null) return R.drawable.ic_launcher_foreground;
            switch (kategori.trim().toLowerCase()) {
                case "alcohol": case "alkohol": return R.drawable.alcohol;
                case "betadin":                 return R.drawable.betadin;
                case "gel":                     return R.drawable.gel;
                case "hansaplast":              return R.drawable.hansaplast;
                case "kain kasa": case "kasa":  return R.drawable.kasa;
                case "koyo":                    return R.drawable.koyo;
                case "minyak kayu putih":       return R.drawable.minyak_kayuputih;
                case "pil": case "vitamin":     return R.drawable.pil;
                default:                        return R.drawable.ic_launcher_foreground;
            }
        }

        @Override
        public int getItemCount() { return list.size(); }

        static class FavViewHolder extends RecyclerView.ViewHolder {
            TextView eks_nama, eks_harga, eks_kategori;
            ImageView eks_gambar;
            ImageButton eks_btn_hapus;
            FavViewHolder(View v) {
                super(v);
                eks_nama = v.findViewById(R.id.eks_nama);
                eks_harga = v.findViewById(R.id.eks_harga);
                eks_kategori = v.findViewById(R.id.eks_kategori);
                eks_gambar = v.findViewById(R.id.eks_gambar);
                eks_btn_hapus = v.findViewById(R.id.eks_btn_hapus);
            }
        }
    }
}