package com.example.sisdent;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class VerPacientesActivity extends AppCompatActivity {

    private static final String TAG = "VerPacientesActivity";

    // Modelo de datos para el Paciente
    public static class Paciente {
        private String nombre;
        private String dni;
        private String fecha;

        public Paciente(String nombre, String dni, String fecha) {
            this.nombre = nombre;
            this.dni = dni;
            this.fecha = fecha;
        }

        public String getNombre() {
            return nombre;
        }

        public String getDni() {
            return dni;
        }

        public String getFecha() {
            return fecha;
        }

        @Override
        public String toString() {
            return nombre + " - DNI: " + dni + " - Fecha: " + fecha;
        }
    }

    private EditText etBuscar, etFecha;
    private ListView listPacientes;

    private ArrayList<Paciente> listaPacientes;
    private ArrayList<Paciente> listaFiltrada;
    private ArrayAdapter<Paciente> adapter;

    private String fechaSeleccionada = "";
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ver_pacientes);

        // Referencias
        etBuscar = findViewById(R.id.etBuscar);
        etFecha = findViewById(R.id.etFecha);
        Button btnBuscar = findViewById(R.id.btnBuscar);
        listPacientes = findViewById(R.id.listPacientes);

        // Inicialización de Firebase
        db = FirebaseFirestore.getInstance();

        // Inicialización de listas y adaptador
        listaPacientes = new ArrayList<>();
        listaFiltrada = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listaFiltrada);
        listPacientes.setAdapter(adapter);

        // Cargar datos desde Firestore
        cargarPacientesDesdeFirestore();

        // 🔹 Selector de fecha
        etFecha.setOnClickListener(v -> mostrarSelectorFecha());

        // 🔹 Botón de búsqueda (opcional, ya que el filtrado es automático)
        btnBuscar.setOnClickListener(v -> filtrarPacientes());

        // 🔹 Filtrado automático mientras escribe
        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override
public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarPacientes();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void cargarPacientesDesdeFirestore() {
        db.collection("pacientes")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        listaPacientes.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            String nombre = document.getString("nombre");
                            String dni = document.getString("dni");
                            String fecha = document.getString("fecha");
                            if (nombre != null && dni != null && fecha != null) {
                                listaPacientes.add(new Paciente(nombre, dni, fecha));
                            }
                        }
                        filtrarPacientes(); // Muestra todos los pacientes inicialmente
                    } else {
                        Log.w(TAG, "Error getting documents.", task.getException());
                        Toast.makeText(VerPacientesActivity.this, "Error al cargar pacientes.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // 📅 Selector de fecha
    private void mostrarSelectorFecha() {
        final Calendar calendario = Calendar.getInstance();
        int year = calendario.get(Calendar.YEAR);
        int mes = calendario.get(Calendar.MONTH);
        int dia = calendario.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog selectorFecha = new DatePickerDialog(
                this,
                (DatePicker view, int year1, int month1, int dayOfMonth) -> {
                    fechaSeleccionada = String.format(Locale.getDefault(), "%04d-%02d-%02d", year1, (month1 + 1), dayOfMonth);
                    etFecha.setText(fechaSeleccionada);
                    filtrarPacientes();
                },
                year, mes, dia
        );
        selectorFecha.show();
    }

    // 🔍 Filtro por nombre, DNI o fecha
    private void filtrarPacientes() {
        String textoBusqueda = etBuscar.getText().toString().trim().toLowerCase(Locale.getDefault());
        listaFiltrada.clear();

        for (Paciente paciente : listaPacientes) {
            String infoPaciente = paciente.toString().toLowerCase(Locale.getDefault());

            boolean coincideBusqueda = textoBusqueda.isEmpty() ||
                    infoPaciente.contains(textoBusqueda);

            boolean coincideFecha = fechaSeleccionada.isEmpty() ||
                    paciente.getFecha().contains(fechaSeleccionada);

            if (coincideBusqueda && coincideFecha) {
                listaFiltrada.add(paciente);
            }
        }

        if (listaFiltrada.isEmpty()) {
            Toast.makeText(this, "No se Encontraron Pacientes", Toast.LENGTH_SHORT).show();
        }

        adapter.notifyDataSetChanged();
    }
}
