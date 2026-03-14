package com.example.sisdent;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private EditText etEmail, etPassword;
    private Button btnLogin;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Comprobar si el usuario ya ha iniciado sesión al iniciar la app
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            verificarRolYRedirigir(currentUser.getUid());
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);

        btnLogin.setOnClickListener(v -> {
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(MainActivity.this, "Por favor, completa todos los campos", Toast.LENGTH_SHORT).show();
                return;
            }

            iniciarSesion(email, password);
        });
    }

    private void iniciarSesion(String email, String password) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        // Si el login es correcto, verificar rol y redirigir
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            verificarRolYRedirigir(user.getUid());
                        }
                    } else {
                        // Si el login falla
                        Log.w(TAG, "signInWithEmail:failure", task.getException());
                        Toast.makeText(MainActivity.this, "Correo o contraseña incorrectos.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void verificarRolYRedirigir(String uid) {
        db.collection("usuarios").document(uid).get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        DocumentSnapshot document = task.getResult();
                        if (document != null && document.exists()) {
                            String rol = document.getString("rol");
                            if ("dueña".equalsIgnoreCase(rol)) {
                                navigateTo(activityduenadashboard.class);
                            } else if ("administradora".equalsIgnoreCase(rol)) {
                                navigateTo(AdminDashboardActivity.class);
                            } else {
                                // Rol no reconocido
                                mAuth.signOut();
                                Toast.makeText(MainActivity.this, "Rol de usuario no válido.", Toast.LENGTH_LONG).show();
                            }
                        } else {
                            // No se encontró documento de usuario
                            mAuth.signOut();
                            Toast.makeText(MainActivity.this, "No se encontró información de rol.", Toast.LENGTH_LONG).show();
                        }
                    } else {
                        // Error al buscar el documento
                        mAuth.signOut();
                        Log.w(TAG, "Error getting document", task.getException());
                        Toast.makeText(MainActivity.this, "Error al verificar el rol.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void navigateTo(Class<?> destination) {
        Intent intent = new Intent(MainActivity.this, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
