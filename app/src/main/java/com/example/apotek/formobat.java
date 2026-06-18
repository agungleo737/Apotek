package com.example.apotek;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class formobat extends AppCompatActivity {

    static final String[] KATEGORI_LIST = {
            "alkohol", "betadin", "gel", "hansaplast",
            "kasa", "koyo", "minyak kayu putih", "pil", "lainnya"
    };
    static int gambarDariKategori(String k) {
        if (k == null) return R.drawable.obatt;
        switch (k.trim().toLowerCase()) {
            case "alkohol":           return R.drawable.alcohol;
            case "betadin":           return R.drawable.betadin;
            case "gel":               return R.drawable.gel;
            case "hansaplast":        return R.drawable.hansaplast;
            case "kasa":              return R.drawable.kasa;
            case "koyo":              return R.drawable.koyo;
            case "minyak kayu putih": return R.drawable.minyak_kayuputih;
            case "pil":               return R.drawable.pil;
            default:                  return R.drawable.obatt;
        }
    }

    private FirebaseFirestore db;
    private String docId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.bahbat2);
        db = FirebaseFirestore.getInstance();
        // Ambil data dari Intent
        Intent intent = getIntent();
        docId = intent.getStringExtra("doc_id");
        boolean isEdit = docId != null;

        // View
        ImageButton  btnBack    = findViewById(R.id.btn_back_tambah);
        TextView     tvJudul    = findViewById(R.id.tv_judul_tambah);
        ImageView    ivPreview  = findViewById(R.id.iv_preview_gambar);
        EditText     etNama     = findViewById(R.id.et_nama);
        EditText     etDeskripsi= findViewById(R.id.et_deskripsi);
        EditText     etHarga    = findViewById(R.id.et_harga);
        EditText     etStok     = findViewById(R.id.et_stok);
        Spinner      spKategori = findViewById(R.id.sp_kategori);
        Button       btnSimpan  = findViewById(R.id.btn_simpan_dialog);
        Button       btnBatal   = findViewById(R.id.btn_batal_dialog);
        tvJudul.setText(isEdit ? "Edit Obat" : "Tambah Obat");
        btnSimpan.setText(isEdit ? "Perbarui" : "Simpan");

        // Setup spinner
        ArrayAdapter<String> spAdp = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, KATEGORI_LIST);
        spKategori.setAdapter(spAdp);

        spKategori.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onNothingSelected(AdapterView<?> p) {}
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                ivPreview.setImageResource(gambarDariKategori(KATEGORI_LIST[pos]));
            }
        });

        // Isi data edit
        if (isEdit) {
            etNama.setText(intent.getStringExtra("nama"));
            etDeskripsi.setText(intent.getStringExtra("deskripsi"));
            etHarga.setText(intent.getStringExtra("harga"));
            etStok.setText(String.valueOf(intent.getIntExtra("stok", 0)));
            String kat = intent.getStringExtra("kategori");
            for (int i = 0; i < KATEGORI_LIST.length; i++) {
                if (KATEGORI_LIST[i].equalsIgnoreCase(kat)) {
                    spKategori.setSelection(i); break;
                }
            }
        }

        // Tombol back & batal
        btnBack.setOnClickListener(v -> finish());
        btnBatal.setOnClickListener(v -> finish());

        // Tombol simpan
        btnSimpan.setOnClickListener(v -> simpan(
                etNama, etDeskripsi, etHarga, etStok, spKategori, isEdit));
    }

    private void simpan(EditText etNama, EditText etDeskripsi,
                        EditText etHarga, EditText etStok,
                        Spinner spKategori, boolean isEdit) {

        String nama      = etNama.getText().toString().trim();
        String deskripsi = etDeskripsi.getText().toString().trim();
        String harga     = etHarga.getText().toString().trim();
        String stokStr   = etStok.getText().toString().trim();
        String kategori  = KATEGORI_LIST[spKategori.getSelectedItemPosition()];

        if (nama.isEmpty() || harga.isEmpty() || stokStr.isEmpty()) {
            toast("Nama, harga, dan stok wajib diisi"); return;
        }
        int stok;
        try { stok = Integer.parseInt(stokStr); }
        catch (NumberFormatException e) { toast("Stok harus angka"); return; }

        Map<String, Object> data = new HashMap<>();
        data.put("nama",      nama);
        data.put("deskripsi", deskripsi);
        data.put("harga",     harga);
        data.put("stok",      stok);
        data.put("kategori",  kategori);
        data.put("gambar",    kategori);

        if (isEdit) {
            db.collection("obat").document(docId).update(data)
                    .addOnSuccessListener(u -> { toast("Obat diperbarui"); finish(); })
                    .addOnFailureListener(e -> toast("Gagal: " + e.getMessage()));
        } else {
            db.collection("obat").add(data)
                    .addOnSuccessListener(ref -> { toast("Obat ditambahkan"); finish(); })
                    .addOnFailureListener(e -> toast("Gagal: " + e.getMessage()));
        }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}