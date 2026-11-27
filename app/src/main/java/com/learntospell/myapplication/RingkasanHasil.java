package com.learntospell.myapplication;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Adapter;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Transaction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class RingkasanHasil extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_ringkasan_hasil);

        Intent intent = getIntent();
        String level = intent.getStringExtra("LEVEL");
        int benar = intent.getIntExtra("JUMLAH_BENAR", 0);
        int salah = intent.getIntExtra("JUMLAH_SALAH", 0);
        int jumlah_soal = intent.getIntExtra("JUMLAH_SOAL", 0);
        ArrayList<String> soalSalah = intent.getStringArrayListExtra("DAFTAR_SALAH");
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, soalSalah);


        ListView listSalah = findViewById(R.id.listSalah);
        listSalah.setAdapter(adapter);

        TextView summaryText = findViewById(R.id.ringkasan);
        summaryText.setText(" Level: " + level + "\n Benar: " + benar +
                "\n Salah: " + salah + "\n Nilai: " + benar * 100 / jumlah_soal);

        Button btnMainLagi = findViewById(R.id.btnMainLagi);
        btnMainLagi.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });

        // --- Tambahan fitur Kembali ke Menu & Simpan High Score ---
        Button btnKeMenu = findViewById(R.id.btnKeMenu);
        btnKeMenu.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent menuIntent = new Intent(RingkasanHasil.this, MenuActivity.class);
                menuIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(menuIntent);
                finish();
            }
        });

        int pengali = 1;
        if ("Medium".equals(level)) {
            pengali = 2;
        } else if ("Hard".equals(level)) {
            pengali = 3;
        }

        int nilaiDasar = benar * 100 / jumlah_soal;
        int skorLeaderboard = nilaiDasar * pengali;

        summaryText.append("\n Bonus Level (" + level + " x" + pengali + "): " + skorLeaderboard);
        simpanHighScore(skorLeaderboard);
    }

    private void simpanHighScore(int nilaiBaru) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String uid = currentUser.getUid();
        DocumentReference userRef = db.collection("users").document(uid);

        db.runTransaction((Transaction.Function<Boolean>) transaction -> {
            DocumentSnapshot snapshot = transaction.get(userRef);
            long highScoreLama = 0;

            if (snapshot.exists() && snapshot.contains("highScore")) {
                Long skorTersimpan = snapshot.getLong("highScore");
                if (skorTersimpan != null) {
                    highScoreLama = skorTersimpan;
                }
            }

            if (nilaiBaru > highScoreLama) {
                Map<String, Object> updateSkor = new HashMap<>();
                updateSkor.put("highScore", nilaiBaru);

                if (!snapshot.exists()) {
                    updateSkor.put("uid", uid);
                    String namaDefault = currentUser.getDisplayName() != null
                            ? currentUser.getDisplayName() : "Pemain";
                    updateSkor.put("username", namaDefault);
                    transaction.set(userRef, updateSkor);
                } else {
                    transaction.set(userRef, updateSkor, SetOptions.merge());
                }
                return true;
            }
            return false;
        }).addOnSuccessListener(isNewHighScore -> {
            if (Boolean.TRUE.equals(isNewHighScore)) {
                Toast.makeText(RingkasanHasil.this,
                        "Rekor tertinggi baru: " + nilaiBaru + "!", Toast.LENGTH_SHORT).show();
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(RingkasanHasil.this,
                    "Gagal menyimpan skor: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }
}