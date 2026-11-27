package com.learntospell.myapplication;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;

public class LeaderboardActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private TextView tvInfoLeaderboard;
    private ArrayList<String> daftarPeringkat;
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leaderboard);

        db = FirebaseFirestore.getInstance();

        tvInfoLeaderboard = findViewById(R.id.tvInfoLeaderboard);
        ListView listLeaderboard = findViewById(R.id.listLeaderboard);
        Button btnKembaliMenu = findViewById(R.id.btnKembaliMenu);

        daftarPeringkat = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, daftarPeringkat);
        listLeaderboard.setAdapter(adapter);

        btnKembaliMenu.setOnClickListener(v -> finish());

        ambilDataLeaderboard();
    }

    private void ambilDataLeaderboard() {
        db.collection("users")
                .orderBy("highScore", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    daftarPeringkat.clear();
                    int peringkat = 1;

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        String username = doc.getString("username");
                        Long highScore = doc.getLong("highScore");

                        if (username == null) username = "Pemain";
                        long skor = (highScore != null) ? highScore : 0;

                        daftarPeringkat.add("#" + peringkat + "   " + username + "  —  " + skor + " poin");
                        peringkat++;
                    }

                    adapter.notifyDataSetChanged();

                    if (daftarPeringkat.isEmpty()) {
                        tvInfoLeaderboard.setText("Belum ada data skor pemain.");
                    } else {
                        tvInfoLeaderboard.setText("Top " + daftarPeringkat.size() + " Nilai Tertinggi");
                    }
                })
                .addOnFailureListener(e -> {
                    tvInfoLeaderboard.setText("Gagal memuat leaderboard.");
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}