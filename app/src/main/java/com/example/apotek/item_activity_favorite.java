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
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

public class item_activity_favorite extends AppCompatActivity {

    private RecyclerView eks_rv_favorit;
    private LinearLayout eks_layout_kosong;
    private FavoriteAdapter adapter;
    private final List<ProductModel> list_favorit = new ArrayList<>();
    private DatabaseReference favRef;
    private String uid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorite);
        ImageButton eks_btn_back = findViewById(R.id.eks_btn_back);
        if (eks_btn_back != null) {
            eks_btn_back.setOnClickListener(v -> finish());
        }

        // 2. Inisialisasi
        eks_rv_favorit = findViewById(R.id.eks_rv_favorit);
        eks_layout_kosong = findViewById(R.id.eks_layout_kosong);

        // 3. adapter
        if (eks_rv_favorit != null) {
            eks_rv_favorit.setLayoutManager(new LinearLayoutManager(this));
            // Mengirim data list dan logika hapus ke adapter
            adapter = new FavoriteAdapter(list_favorit, this::hapus_favorit);
            eks_rv_favorit.setAdapter(adapter);
        }

        // 4. Cek Firebase
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            uid = auth.getCurrentUser().getUid();
            favRef = FirebaseDatabase.getInstance().getReference("users").child(uid).child("favorites");
            load_favorit_realtime();
        } else {
            Toast.makeText(this, "User belum login!", Toast.LENGTH_SHORT).show();
        }
    }

    private void load_favorit_realtime() {
        if (favRef == null) return;

        favRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                list_favorit.clear();
                for (DataSnapshot doc : snapshot.getChildren()) {
                    ProductModel item = doc.getValue(ProductModel.class);
                    if (item != null) {
                        item.setId(doc.getKey());
                        list_favorit.add(item);
                    }
                }
                cek_kosong();
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(item_activity_favorite.this, "Gagal memuat data: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void hapus_favorit(ProductModel item) {
        if (favRef != null && item.getId() != null) {
            favRef.child(item.getId()).removeValue()
                    .addOnSuccessListener(v -> Toast.makeText(item_activity_favorite.this, item.getNama() + " dihapus dari favorit", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e -> Toast.makeText(item_activity_favorite.this, "Gagal menghapus", Toast.LENGTH_SHORT).show());
        }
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
    interface OnHapusClickListener {
        void klik(ProductModel item);
    }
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
            h.eks_harga.setText("Rp " + item.getHarga());
            h.eks_kategori.setText(item.getKategori());
            h.eks_gambar.setImageResource(R.drawable.ic_launcher_foreground);
            h.eks_btn_hapus.setOnClickListener(v -> cb_hapus.klik(item));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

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