package com.learntospell.myapplication;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class MenuActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private GoogleSignInClient mGoogleSignInClient;
    private ActivityResultLauncher<Intent> googleSignInLauncher;
    private static final String TAG_LC = "Lifecycle";

    private Button btnGoogleSignIn, btnLogout, btnMain, btnLeaderboard, btnSubmitUsername;
    private TextView tvStatusUser;
    private EditText etUsername;
    private LinearLayout layoutInputUsername;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu);

        // 1. Inisialisasi Firebase Auth, Firestore & Google Sign-In
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        googleSignInLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                        try {
                            GoogleSignInAccount account = task.getResult(ApiException.class);
                            if (account != null) {
                                firebaseAuthWithGoogle(account.getIdToken());
                            }
                        } catch (ApiException e) {
                            Toast.makeText(this, "Login Google Gagal: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );

        // 2. Hubungkan Komponen UI
        tvStatusUser = findViewById(R.id.tvStatusUser);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        layoutInputUsername = findViewById(R.id.layoutInputUsername);
        etUsername = findViewById(R.id.editUsername);
        btnSubmitUsername = findViewById(R.id.btnSubmitUsername);
        btnLogout = findViewById(R.id.btnLogout);
        btnMain = findViewById(R.id.btnMain);
        btnLeaderboard = findViewById(R.id.btnLeaderboard);

        // Tombol Login Google
        btnGoogleSignIn.setOnClickListener(v -> {
            Intent signInIntent = mGoogleSignInClient.getSignInIntent();
            googleSignInLauncher.launch(signInIntent);
        });

        // Tombol Submit Username Baru
        btnSubmitUsername.setOnClickListener(v -> {
            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser == null) return;

            String usernameBaru = etUsername.getText().toString().trim();
            if (usernameBaru.isEmpty()) {
                etUsername.setError("Nama pemain tidak boleh kosong!");
                return;
            }

            btnSubmitUsername.setEnabled(false); // Cegah klik ganda saat menyimpan

            Map<String, Object> dataUser = new HashMap<>();
            dataUser.put("uid", currentUser.getUid());
            dataUser.put("username", usernameBaru);
            dataUser.put("highScore", 0); // <-- Tambahkan baris ini

            db.collection("users").document(currentUser.getUid())
                    .set(dataUser)
                    .addOnSuccessListener(unused -> {
                        btnSubmitUsername.setEnabled(true);
                        etUsername.setText("");
                        Toast.makeText(MenuActivity.this, "Username disimpan!", Toast.LENGTH_SHORT).show();

                        // Sembunyikan form input, tampilkan menu utama
                        tvStatusUser.setText("Halo, " + usernameBaru + "!");
                        layoutInputUsername.setVisibility(View.GONE);
                        btnLogout.setVisibility(View.VISIBLE);
                        btnLeaderboard.setVisibility(View.VISIBLE);
                        btnMain.setVisibility(View.VISIBLE);
                    })
                    .addOnFailureListener(e -> {
                        btnSubmitUsername.setEnabled(true);
                        Toast.makeText(MenuActivity.this, "Gagal menyimpan: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        });

        // Tombol Logout
        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            mGoogleSignInClient.signOut().addOnCompleteListener(this, task -> {
                Toast.makeText(MenuActivity.this, "Berhasil Logout", Toast.LENGTH_SHORT).show();
                updateUI(null);
            });
        });

        // Tombol Pindah ke Halaman Game (MainActivity)
        btnMain.setOnClickListener(v -> {
            Intent intent = new Intent(MenuActivity.this, MainActivity.class);
            startActivity(intent);
        });

        btnLeaderboard.setOnClickListener(v -> {
            Intent intent = new Intent(MenuActivity.this, LeaderboardActivity.class);
            startActivity(intent);
        });
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            updateUI(user);
                        }
                    } else {
                        Toast.makeText(MenuActivity.this, "Autentikasi Firebase Gagal", Toast.LENGTH_SHORT).show();
                        updateUI(null);
                    }
                });
    }

    private void updateUI(FirebaseUser user) {
        if (user != null) {
            tvStatusUser.setText("Memuat profil pemain...");

            // Sembunyikan semua tombol dulu sampai pengecekan Firestore selesai
            btnGoogleSignIn.setVisibility(View.GONE);
            layoutInputUsername.setVisibility(View.GONE);
            btnLogout.setVisibility(View.GONE);
            btnLeaderboard.setVisibility(View.GONE);
            btnMain.setVisibility(View.GONE);

            Log.d("FirebaseAuth", "User aktif: " + user.getEmail() + " | UID: " + user.getUid());
            cekDanAmbilUsername(user);
        } else {
            // Kondisi BELUM LOGIN / SUDAH LOGOUT
            tvStatusUser.setText("Status: Belum login (Silakan Sign-In)");

            btnGoogleSignIn.setVisibility(View.VISIBLE);
            layoutInputUsername.setVisibility(View.GONE);
            btnLogout.setVisibility(View.GONE);
            btnLeaderboard.setVisibility(View.GONE);
            btnMain.setVisibility(View.GONE);
        }
    }

    private void cekDanAmbilUsername(FirebaseUser user) {
        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists() && documentSnapshot.contains("username")) {
                        // SUDAH PERNAH LOGIN: Langsung tampilkan menu utama
                        String username = documentSnapshot.getString("username");
                        tvStatusUser.setText("Halo, " + username + "!");

                        layoutInputUsername.setVisibility(View.GONE);
                        btnLogout.setVisibility(View.VISIBLE);
                        btnLeaderboard.setVisibility(View.VISIBLE);
                        btnMain.setVisibility(View.VISIBLE);
                    } else {
                        // PERTAMA KALI LOGIN: Hanya tampilkan input nama pemain & Submit
                        tvStatusUser.setText("Selamat datang! Masukkan nama pemain dulu:");

                        layoutInputUsername.setVisibility(View.VISIBLE);
                        btnLogout.setVisibility(View.GONE);
                        btnLeaderboard.setVisibility(View.GONE);
                        btnMain.setVisibility(View.GONE);
                    }
                })
                .addOnFailureListener(e -> {
                    tvStatusUser.setText("Gagal memuat profil pemain.");
                    Toast.makeText(this, "Error Firestore: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e("Firestore", "Gagal cek username", e);
                });
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG_LC, "onStart");

        if (mAuth != null) {
            updateUI(mAuth.getCurrentUser());
        }
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG_LC, "onRestart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG_LC, "onResume");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG_LC, "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG_LC, "onStop");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG_LC, "onDestroy, isFinishing=" + isFinishing()
                + ", isChangingConfigurations=" + isChangingConfigurations());
    }
}