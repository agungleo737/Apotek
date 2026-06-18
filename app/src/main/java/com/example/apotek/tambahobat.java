package com.example.apotek;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.*;

public class tambahobat extends AppCompatActivity {

    private FirebaseFirestore db;
    private List<Map<String, Object>> listObat = new ArrayList<>();
    private ObatManagerAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.bahbat);
        db = FirebaseFirestore.getInstance();
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Kelola Obat");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        RecyclerView rv = findViewById(R.id.rv_kelola_obat);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ObatManagerAdapter(listObat, this::bukaEdit, this::hapusObat);
        rv.setAdapter(adapter);

        // tambah dan buka obat
        findViewById(R.id.fab_tambah_obat).setOnClickListener(v ->
                startActivity(new Intent(this, formobat.class)));
        findViewById(R.id.btn_back_kelola).setOnClickListener(v -> finish());

        loadObat();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadObat();
    }
    private void loadObat() {
        db.collection("obat").get().addOnSuccessListener(snap -> {
            listObat.clear();
            for (DocumentSnapshot doc : snap.getDocuments()) {
                Map<String, Object> m = new HashMap<>(doc.getData());
                m.put("__id", doc.getId());
                listObat.add(m);
            }
            adapter.notifyDataSetChanged();
        }).addOnFailureListener(e -> toast("Gagal memuat: " + e.getMessage()));
    }

    private void bukaEdit(Map<String, Object> data) {
        Intent i = new Intent(this, formobat.class);
        i.putExtra("doc_id",    (String) data.get("__id"));
        i.putExtra("nama",      str(data, "nama"));
        i.putExtra("deskripsi", str(data, "deskripsi"));
        i.putExtra("harga",     str(data, "harga"));
        i.putExtra("kategori",  str(data, "kategori"));
        Object stok = data.get("stok");
        i.putExtra("stok", stok instanceof Long ? ((Long) stok).intValue() : 0);
        startActivity(i);
    }
    private void hapusObat(Map<String, Object> data) {
        String id = (String) data.get("__id");
        if (id == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Hapus Obat")
                .setMessage("Yakin hapus \"" + data.get("nama") + "\"?")
                .setPositiveButton("Hapus", (d, w) ->
                        db.collection("obat").document(id).delete()
                                .addOnSuccessListener(v -> { toast("Obat dihapus"); loadObat(); })
                                .addOnFailureListener(e -> toast("Gagal: " + e.getMessage())))
                .setNegativeButton("Batal", null)
                .show();
    }

    private void toast(String msg) { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show(); }
    private String str(Map<String, Object> m, String k) { Object v = m.get(k); return v != null ? v.toString() : ""; }
    @Override public boolean onSupportNavigateUp() { finish(); return true; }

    // adapter
    static class ObatManagerAdapter extends RecyclerView.Adapter<ObatManagerAdapter.VH> {
        interface OnEdit   { void edit(Map<String, Object> data); }
        interface OnDelete { void delete(Map<String, Object> data); }
        private final List<Map<String, Object>> list;
        private final OnEdit onEdit; private final OnDelete onDelete;

        ObatManagerAdapter(List<Map<String, Object>> list, OnEdit e, OnDelete d) {
            this.list = list; this.onEdit = e; this.onDelete = d;
        }
        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.cartmanager, parent, false);
            return new VH(v);
        }
        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            Map<String, Object> item = list.get(pos);
            h.tvNama.setText(str(item, "nama"));
            h.tvKategori.setText(str(item, "kategori"));
            h.tvHarga.setText("Rp " + str(item, "harga"));
            h.tvStok.setText("Stok: " + str(item, "stok"));
            h.ivGambar.setImageResource(formobat.gambarDariKategori(str(item, "kategori")));
            h.btnEdit.setOnClickListener(v -> onEdit.edit(item));
            h.btnHapus.setOnClickListener(v -> onDelete.delete(item));
        }

        @Override public int getItemCount() { return list.size(); }
        private static String str(Map<String, Object> m, String k) { Object v = m.get(k); return v != null ? v.toString() : "-"; }
        static class VH extends RecyclerView.ViewHolder {
            TextView tvNama, tvHarga, tvStok, tvKategori;
            android.widget.ImageView ivGambar;
            ImageButton btnEdit, btnHapus;
            VH(View v) {
                super(v);
                tvNama     = v.findViewById(R.id.tv_nama_manager);
                tvHarga    = v.findViewById(R.id.tv_harga_manager);
                tvStok     = v.findViewById(R.id.tv_stok_manager);
                tvKategori = v.findViewById(R.id.tv_kategori_manager);
                ivGambar   = v.findViewById(R.id.iv_gambar_manager);
                btnEdit    = v.findViewById(R.id.btn_edit_manager);
                btnHapus   = v.findViewById(R.id.btn_hapus_manager);
            }
        }
    }
}