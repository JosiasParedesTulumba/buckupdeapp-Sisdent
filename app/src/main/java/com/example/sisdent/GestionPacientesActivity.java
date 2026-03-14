package com.example.sisdent;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Locale;

public class GestionPacientesActivity extends AppCompatActivity {

    private static final String TAG = "GestionPacientesAct";

    // Modelo de datos para Paciente
    public static class Paciente {
        private String nombre;
        private String dni;
        private String tratamiento;

        public Paciente() {}

        public Paciente(String nombre, String dni, String tratamiento) {
            this.nombre = nombre;
            this.dni = dni;
            this.tratamiento = tratamiento;
        }

        public String getNombre() { return nombre; }
        public String getDni() { return dni; }
        public String getTratamiento() { return tratamiento; }
    }

    // Adaptador para el RecyclerView
    public class PacienteAdapter extends RecyclerView.Adapter<PacienteAdapter.PacienteViewHolder> {
        private ArrayList<Paciente> pacienteList;

        public PacienteAdapter(ArrayList<Paciente> pacienteList) {
            this.pacienteList = pacienteList;
        }

        @NonNull
        @Override
        public PacienteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_paciente, parent, false);
            return new PacienteViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PacienteViewHolder holder, int position) {
            Paciente paciente = pacienteList.get(position);
            holder.tvPacienteNombre.setText(paciente.getNombre());
            holder.tvPacienteDni.setText("DNI: " + paciente.getDni());
            holder.tvUltimoTratamiento.setText("Último Tratamiento: " + paciente.getTratamiento());
        }

        @Override
        public int getItemCount() {
            return pacienteList.size();
        }

        public class PacienteViewHolder extends RecyclerView.ViewHolder {
            TextView tvPacienteNombre, tvPacienteDni, tvUltimoTratamiento;

            public PacienteViewHolder(@NonNull View itemView) {
                super(itemView);
                tvPacienteNombre = itemView.findViewById(R.id.tvPacienteNombre);
                tvPacienteDni = itemView.findViewById(R.id.tvPacienteDni);
                tvUltimoTratamiento = itemView.findViewById(R.id.tvUltimoTratamiento);
            }
        }
    }

    private RecyclerView recyclerPacientes;
    private EditText etBuscarPaciente;

    private PacienteAdapter adapter;
    private ArrayList<Paciente> listaPacientes;
    private ArrayList<Paciente> listaFiltrada;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gestion_pacientes);

        // Inicializar Firebase
        db = FirebaseFirestore.getInstance();

        // Referencias de la UI
        recyclerPacientes = findViewById(R.id.recyclerPacientes);
        etBuscarPaciente = findViewById(R.id.etBuscarPaciente);

        // Inicialización de listas
        listaPacientes = new ArrayList<>();
        listaFiltrada = new ArrayList<>();

        // Configuración del RecyclerView
        recyclerPacientes.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PacienteAdapter(listaFiltrada);
        recyclerPacientes.setAdapter(adapter);

        // Cargar datos de Firestore
        cargarPacientesDesdeFirestore();

        // Listener para la búsqueda
        etBuscarPaciente.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarPacientes(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void cargarPacientesDesdeFirestore() {
        db.collection("pacientes")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        listaPacientes.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Paciente paciente = document.toObject(Paciente.class);
                            listaPacientes.add(paciente);
                        }
                        filtrarPacientes(""); // Mostrar todos los pacientes inicialmente
                    } else {
                        Log.w(TAG, "Error getting documents.", task.getException());
                        Toast.makeText(this, "Error al cargar pacientes.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void filtrarPacientes(String texto) {
        listaFiltrada.clear();
        String textoBusqueda = texto.toLowerCase(Locale.getDefault());

        if (texto.isEmpty()) {
            listaFiltrada.addAll(listaPacientes);
        } else {
            for (Paciente paciente : listaPacientes) {
                if (paciente.getNombre().toLowerCase(Locale.getDefault()).contains(textoBusqueda) ||
                    (paciente.getDni() != null && paciente.getDni().contains(textoBusqueda))) {
                    listaFiltrada.add(paciente);
                }
            }
        }

        if (listaFiltrada.isEmpty()) {
            Toast.makeText(this, "No se encontraron pacientes", Toast.LENGTH_SHORT).show();
        }

        adapter.notifyDataSetChanged();
    }
}
