package com.example.sisdent;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

public class GestionAdministradorasActivity extends AppCompatActivity {

    private static final String TAG = "GestionAdminsActivity";

    private EditText etNombreAdmin, etCorreoAdmin, etContrasenaAdmin, etDniAdmin;
    private Spinner spSedeAsignada;
    private Button btnRegistrarAdmin;
    private LinearLayout layoutAdministradoras;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    // Guardamos referencia a la dueña para no perderla al crear una nueva cuenta
    private FirebaseUser duenaUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gestion_administradoras);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Guardar la referencia a la dueña ANTES de cualquier operación de auth
        duenaUser = mAuth.getCurrentUser();

        // Referencias al XML
        etNombreAdmin = findViewById(R.id.etNombreAdmin);
        etCorreoAdmin = findViewById(R.id.etCorreoAdmin);
        etContrasenaAdmin = findViewById(R.id.etContrasenaAdmin);
        etDniAdmin = findViewById(R.id.etDniAdmin);
        spSedeAsignada = findViewById(R.id.spSedeAsignada);
        btnRegistrarAdmin = findViewById(R.id.btnRegistrarAdmin);
        layoutAdministradoras = findViewById(R.id.layoutAdministradoras);

        // Configurar Spinner de sedes
        spSedeAsignada.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                getResources().getStringArray(R.array.sedes_array)));

        cargarAdministradoras();

        btnRegistrarAdmin.setOnClickListener(v -> registrarAdministradora());
    }

    private void registrarAdministradora() {
        String nombre = etNombreAdmin.getText().toString().trim();
        String correo = etCorreoAdmin.getText().toString().trim();
        String contrasena = etContrasenaAdmin.getText().toString().trim();
        String sede = spSedeAsignada.getSelectedItem().toString();
        String dni = etDniAdmin.getText().toString().trim();

        if (nombre.isEmpty() || correo.isEmpty() || contrasena.isEmpty() || dni.isEmpty()
                || spSedeAsignada.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Completa todos los campos, incluyendo el DNI y la sede", Toast.LENGTH_SHORT).show();
            return;
        }

        if (contrasena.length() < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validar DNI: exactamente 8 dígitos numéricos
        if (dni.length() != 8 || !dni.matches("\\d+")) {
            Toast.makeText(this, "El DNI debe tener exactamente 8 dígitos numéricos", Toast.LENGTH_SHORT).show();
            return;
        }

        btnRegistrarAdmin.setEnabled(false);

        // SOLUCIÓN AL BUG: Usar una segunda instancia de FirebaseAuth para crear
        // la nueva cuenta sin afectar la sesión activa de la dueña.
        FirebaseAuth authSecundario = FirebaseAuth.getInstance();

        authSecundario.createUserWithEmailAndPassword(correo, contrasena)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String newUid = task.getResult().getUser().getUid();

                        // Guardar datos del nuevo admin en Firestore
                        guardarDatosAdminEnFirestore(newUid, nombre, correo, sede, dni);

                        // RESTAURAR la sesión de la dueña inmediatamente después
                        // para evitar que Firebase la cierre
                        if (duenaUser != null) {
                            mAuth.updateCurrentUser(duenaUser)
                                    .addOnCompleteListener(updateTask -> {
                                        if (!updateTask.isSuccessful()) {
                                            Log.w(TAG, "No se pudo restaurar sesión de la dueña", updateTask.getException());
                                        }
                                    });
                        }
                    } else {
                        Log.w(TAG, "createUserWithEmail:failure", task.getException());
                        String errorMsg = task.getException() != null
                                ? task.getException().getMessage()
                                : "Error desconocido";
                        Toast.makeText(this, "Error al crear el usuario: " + errorMsg, Toast.LENGTH_LONG).show();
                        btnRegistrarAdmin.setEnabled(true);
                    }
                });
    }

    private void guardarDatosAdminEnFirestore(String uid, String nombre, String correo, String sede, String dni) {
        Map<String, Object> usuario = new HashMap<>();
        usuario.put("nombre", nombre);
        usuario.put("email", correo);
        usuario.put("sede", sede);
        usuario.put("rol", "administradora");
        usuario.put("dni", dni);

        db.collection("usuarios").document(uid).set(usuario)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Administradora registrada correctamente", Toast.LENGTH_SHORT).show();
                    limpiarCampos();
                    cargarAdministradoras();
                    btnRegistrarAdmin.setEnabled(true);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error writing document", e);
                    Toast.makeText(this, "Error al guardar la información.", Toast.LENGTH_SHORT).show();
                    btnRegistrarAdmin.setEnabled(true);
                });
    }

    private void cargarAdministradoras() {
        db.collection("usuarios").whereEqualTo("rol", "administradora").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    layoutAdministradoras.removeAllViews();

                    if (queryDocumentSnapshots.isEmpty()) {
                        TextView emptyMsg = new TextView(this);
                        emptyMsg.setText("No hay administradoras registradas aún.");
                        emptyMsg.setPadding(16, 16, 16, 16);
                        layoutAdministradoras.addView(emptyMsg);
                        return;
                    }

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        String nombre = document.getString("nombre");
                        String sede = document.getString("sede");
                        addAdminALista(nombre, sede);
                    }
                })
                .addOnFailureListener(e ->
                    Log.w(TAG, "Error al cargar administradoras", e));
    }

    private void addAdminALista(String nombre, String sede) {
        LayoutInflater inflater = LayoutInflater.from(this);
        View view = inflater.inflate(android.R.layout.simple_list_item_2, layoutAdministradoras, false);
        ((TextView) view.findViewById(android.R.id.text1)).setText(nombre);
        ((TextView) view.findViewById(android.R.id.text2)).setText("Sede: " + sede);
        layoutAdministradoras.addView(view);
    }

    private void limpiarCampos() {
        etNombreAdmin.setText("");
        etCorreoAdmin.setText("");
        etContrasenaAdmin.setText("");
        etDniAdmin.setText("");
        spSedeAsignada.setSelection(0);
    }
}
