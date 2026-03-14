package com.example.sisdent;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AdminDashboardActivity extends AppCompatActivity {

    private static final String TAG = "AdminDashboardActivity";

    private TextView tvSede, tvPacientesDelDiaTitulo;
    private EditText etNombre, etDni, etCelular, etReferencias, etTratamiento, etMontoPagado;
    private Spinner spDoctor, spTipoPago, spMetodoPago;
    private Button btnRegistrar, btnCerrarSesion;
    private LinearLayout layoutPacientesDelDia;
    private ProgressBar progressBar;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    // La sede se carga dinámicamente desde Firestore (ya no está hardcodeada)
    private String sedeAsignada = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        bindViews();
        setupSpinners();

        // Cargar la sede del usuario desde su perfil en Firestore
        cargarPerfilYInicializar();
    }

    private void bindViews() {
        tvSede = findViewById(R.id.tvSede);
        tvPacientesDelDiaTitulo = findViewById(R.id.tvPacientesDelDiaTitulo);
        etNombre = findViewById(R.id.etNombre);
        etDni = findViewById(R.id.etDni);
        etCelular = findViewById(R.id.etCelular);
        etReferencias = findViewById(R.id.etReferencias);
        etTratamiento = findViewById(R.id.etTratamiento);
        etMontoPagado = findViewById(R.id.etMontoPagado);
        spDoctor = findViewById(R.id.spDoctor);
        spTipoPago = findViewById(R.id.spTipoPago);
        spMetodoPago = findViewById(R.id.spMetodoPago);
        btnRegistrar = findViewById(R.id.btnRegistrar);
        layoutPacientesDelDia = findViewById(R.id.layoutPacientesDelDia);

        // Botón cerrar sesión (corregido: admins también pueden cerrar sesión)
        btnCerrarSesion = findViewById(R.id.btnCerrarSesionAdmin);
        if (btnCerrarSesion != null) {
            btnCerrarSesion.setOnClickListener(v -> {
                mAuth.signOut();
                Intent intent = new Intent(AdminDashboardActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        }

        btnRegistrar.setOnClickListener(v -> registrarPaciente());
    }

    /**
     * Carga el perfil del usuario (incluyendo su sede asignada) desde Firestore.
     * Solo después de obtener la sede se inicializa el resto de la UI.
     */
    private void cargarPerfilYInicializar() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            // Usuario no autenticado, regresar al login
            navigateToLogin();
            return;
        }

        String uid = currentUser.getUid();
        db.collection("usuarios").document(uid).get()
                .addOnSuccessListener(document -> {
                    if (document != null && document.exists()) {
                        sedeAsignada = document.getString("sede");
                        if (sedeAsignada == null || sedeAsignada.isEmpty()) {
                            sedeAsignada = "Sin sede asignada";
                            Log.w(TAG, "El admin no tiene sede asignada en Firestore");
                        }
                        // Actualizar UI con la sede real
                        tvSede.setText(sedeAsignada);
                        tvPacientesDelDiaTitulo.setText(
                                String.format("Pacientes del día (Sede: %s)", sedeAsignada));
                        // Cargar pacientes ahora que ya tenemos la sede
                        cargarPacientesDelDia();
                    } else {
                        Toast.makeText(this, "No se encontró el perfil de usuario.", Toast.LENGTH_LONG).show();
                        navigateToLogin();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error al cargar perfil", e);
                    Toast.makeText(this, "Error al cargar datos de sesión.", Toast.LENGTH_SHORT).show();
                    navigateToLogin();
                });
    }

    private void setupSpinners() {
        spDoctor.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                getResources().getStringArray(R.array.doctores_array)));
        spTipoPago.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                getResources().getStringArray(R.array.tipos_pago_array)));
        spMetodoPago.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                getResources().getStringArray(R.array.metodos_pago_array)));

        // Si el tipo de pago es "Gratis", deshabilitar método y monto
        spTipoPago.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String tipoSeleccionado = parent.getItemAtPosition(position).toString();
                if ("Gratis".equalsIgnoreCase(tipoSeleccionado)) {
                    spMetodoPago.setEnabled(false);
                    etMontoPagado.setEnabled(false);
                    spMetodoPago.setSelection(0);
                    etMontoPagado.setText("");
                } else {
                    spMetodoPago.setEnabled(true);
                    etMontoPagado.setEnabled(true);
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void registrarPaciente() {
        String nombre = etNombre.getText().toString().trim();
        String dni = etDni.getText().toString().trim();
        String celular = etCelular.getText().toString().trim();
        String referencias = etReferencias.getText().toString().trim();
        String tratamiento = etTratamiento.getText().toString().trim();
        String doctor = spDoctor.getSelectedItem().toString();
        String tipoPago = spTipoPago.getSelectedItem().toString();
        String metodoPago = spMetodoPago.isEnabled() ? spMetodoPago.getSelectedItem().toString() : "N/A";
        String montoPagadoStr = etMontoPagado.isEnabled() ? etMontoPagado.getText().toString().trim() : "0";

        // Validaciones básicas
        if (nombre.isEmpty() || dni.isEmpty() || celular.isEmpty() || tratamiento.isEmpty()
                || spDoctor.getSelectedItemPosition() == 0
                || spTipoPago.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Completa los campos obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validar DNI: exactamente 8 dígitos numéricos
        if (dni.length() != 8 || !dni.matches("\\d+")) {
            Toast.makeText(this, "El DNI debe tener exactamente 8 dígitos numéricos", Toast.LENGTH_SHORT).show();
            return;
        }

        double montoPagado = 0;
        if (!montoPagadoStr.isEmpty() && !montoPagadoStr.equals("0")) {
            try {
                montoPagado = Double.parseDouble(montoPagadoStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "El monto pagado no es un número válido", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        // Verificar que la sede esté cargada
        if (sedeAsignada.isEmpty() || sedeAsignada.equals("Sin sede asignada")) {
            Toast.makeText(this, "Tu sede no está configurada. Contacta a la administración.", Toast.LENGTH_LONG).show();
            return;
        }

        // Construir el objeto paciente
        Map<String, Object> paciente = new HashMap<>();
        paciente.put("nombre", nombre);
        paciente.put("dni", dni);
        paciente.put("celular", celular);
        paciente.put("referencias", referencias);
        paciente.put("tratamiento", tratamiento);
        paciente.put("doctor", doctor);
        paciente.put("sede", sedeAsignada);
        paciente.put("fecha_registro", new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date()));

        Map<String, Object> infoPago = new HashMap<>();
        infoPago.put("tipo", tipoPago);
        infoPago.put("metodo", metodoPago);
        infoPago.put("monto", montoPagado);
        paciente.put("pago", infoPago);

        btnRegistrar.setEnabled(false);
        db.collection("pacientes")
                .add(paciente)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Paciente registrado con éxito", Toast.LENGTH_SHORT).show();
                    limpiarCampos();
                    cargarPacientesDelDia();
                    btnRegistrar.setEnabled(true);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error al registrar paciente", e);
                    Toast.makeText(this, "Error al registrar paciente", Toast.LENGTH_SHORT).show();
                    btnRegistrar.setEnabled(true);
                });
    }

    private void cargarPacientesDelDia() {
        if (sedeAsignada.isEmpty()) return;

        String fechaHoy = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        layoutPacientesDelDia.removeAllViews();

        db.collection("pacientes")
                .whereEqualTo("sede", sedeAsignada)
                .whereEqualTo("fecha_registro", fechaHoy)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        layoutPacientesDelDia.removeAllViews();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            String nombre = document.getString("nombre");
                            String tratamiento = document.getString("tratamiento");
                            addPacienteALista(nombre, tratamiento);
                        }
                        if (layoutPacientesDelDia.getChildCount() == 0) {
                            addMensajeListaVacia();
                        }
                    } else {
                        Log.w(TAG, "Error al cargar pacientes del día.", task.getException());
                    }
                });
    }

    private void addPacienteALista(String nombre, String tratamiento) {
        LayoutInflater inflater = LayoutInflater.from(this);
        View view = inflater.inflate(android.R.layout.simple_list_item_2, layoutPacientesDelDia, false);
        ((TextView) view.findViewById(android.R.id.text1)).setText(nombre);
        ((TextView) view.findViewById(android.R.id.text2)).setText("Tratamiento: " + tratamiento);
        layoutPacientesDelDia.addView(view);
    }

    private void addMensajeListaVacia() {
        TextView emptyView = new TextView(this);
        emptyView.setText("No hay pacientes registrados hoy en esta sede.");
        emptyView.setPadding(16, 16, 16, 16);
        layoutPacientesDelDia.addView(emptyView);
    }

    private void limpiarCampos() {
        etNombre.setText("");
        etDni.setText("");
        etCelular.setText("");
        etReferencias.setText("");
        etTratamiento.setText("");
        etMontoPagado.setText("");
        spDoctor.setSelection(0);
        spTipoPago.setSelection(0);
        spMetodoPago.setSelection(0);
    }

    private void navigateToLogin() {
        mAuth.signOut();
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
