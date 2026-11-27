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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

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

        simpanHighScore(benar * 100 / jumlah_soal);
    }

    private void simpanHighScore(int nilaiBaru) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String uid = currentUser.getUid();

        db.collection("users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    long highScoreLama = 0;
                    if (documentSnapshot.exists() && documentSnapshot.contains("highScore")) {
                        Long skorTersimpan = documentSnapshot.getLong("highScore");
                        if (skorTersimpan != null) {
                            highScoreLama = skorTersimpan;
                        }
                    }

                    if (nilaiBaru > highScoreLama) {
                        Map<String, Object> updateSkor = new HashMap<>();
                        updateSkor.put("highScore", nilaiBaru);

                        db.collection("users").document(uid)
                                .set(updateSkor, SetOptions.merge())
                                .addOnSuccessListener(unused ->
                                        Toast.makeText(RingkasanHasil.this, "Rekor tertinggi baru: " + nilaiBaru + "!", Toast.LENGTH_SHORT).show()
                                );
                    }
                });
    }
}