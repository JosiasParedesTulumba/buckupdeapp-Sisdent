package com.example.sisdent;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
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

public class GestionCitasActivity extends AppCompatActivity {

    private static final String TAG = "GestionCitasActivity";

    // Modelo de datos para una Cita
    public static class Cita {
        private String pacienteNombre;
        private String tratamiento;
        private String fecha;
        private String sede;
        private String doctor;

        // Constructor vacío requerido para Firestore
        public Cita() {}

        public Cita(String pacienteNombre, String tratamiento, String fecha, String sede, String doctor) {
            this.pacienteNombre = pacienteNombre;
            this.tratamiento = tratamiento;
            this.fecha = fecha;
            this.sede = sede;
            this.doctor = doctor;
        }

        public String getPacienteNombre() { return pacienteNombre; }
        public String getTratamiento() { return tratamiento; }
        public String getFecha() { return fecha; }
        public String getSede() { return sede; }
        public String getDoctor() { return doctor; }
    }

    // Adaptador para el RecyclerView
    public class CitaAdapter extends RecyclerView.Adapter<CitaAdapter.CitaViewHolder> {
        private ArrayList<Cita> citasList;

        public CitaAdapter(ArrayList<Cita> citasList) {
            this.citasList = citasList;
        }

        @NonNull
        @Override
        public CitaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cita, parent, false);
            return new CitaViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull CitaViewHolder holder, int position) {
            Cita cita = citasList.get(position);
            holder.tvPacienteNombre.setText(cita.getPacienteNombre());
            holder.tvTratamiento.setText(cita.getTratamiento());
            holder.tvFechaCita.setText(cita.getFecha());
        }

        @Override
        public int getItemCount() {
            return citasList.size();
        }

        public class CitaViewHolder extends RecyclerView.ViewHolder {
            TextView tvPacienteNombre, tvTratamiento, tvFechaCita;

            public CitaViewHolder(@NonNull View itemView) {
                super(itemView);
                tvPacienteNombre = itemView.findViewById(R.id.tvPacienteNombre);
                tvTratamiento = itemView.findViewById(R.id.tvTratamiento);
                tvFechaCita = itemView.findViewById(R.id.tvFechaCita);
            }
        }
    }

    // Componentes de la UI
    private RecyclerView recyclerCitas;
    private Spinner spinnerSede, spinnerDoctor;
    private EditText etBuscarCita;

    private CitaAdapter adapter;
    private ArrayList<Cita> listaCitas;
    private ArrayList<Cita> listaFiltrada;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gestion_citas);

        // Inicialización de Firebase
        db = FirebaseFirestore.getInstance();

        // Referencias de la UI
        recyclerCitas = findViewById(R.id.recyclerCitas);
        spinnerSede = findViewById(R.id.spinnerSede);
        spinnerDoctor = findViewById(R.id.spinnerDoctor);
        etBuscarCita = findViewById(R.id.etBuscarCita);

        // Inicialización de listas
        listaCitas = new ArrayList<>();
        listaFiltrada = new ArrayList<>();

        // Configuración del RecyclerView
        recyclerCitas.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CitaAdapter(listaFiltrada);
        recyclerCitas.setAdapter(adapter);

        // Configuración de Spinners
        setupSpinners();

        // Cargar datos
        cargarCitasDesdeFirestore();

        // Listeners para el filtrado
        etBuscarCita.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filtrarCitas();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupSpinners() {
        // Adaptadores para los spinners usando los arrays de strings.xml
        ArrayAdapter<CharSequence> sedeAdapter = ArrayAdapter.createFromResource(this,
                R.array.sedes_array, android.R.layout.simple_spinner_item);
        sedeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSede.setAdapter(sedeAdapter);

        ArrayAdapter<CharSequence> doctorAdapter = ArrayAdapter.createFromResource(this,
                R.array.doctores_array, android.R.layout.simple_spinner_item);
        doctorAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDoctor.setAdapter(doctorAdapter);

        // Listeners para detectar selección
        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filtrarCitas();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };

        spinnerSede.setOnItemSelectedListener(listener);
        spinnerDoctor.setOnItemSelectedListener(listener);
    }

    private void cargarCitasDesdeFirestore() {
        db.collection("citas")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        listaCitas.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            Cita cita = document.toObject(Cita.class);
                            listaCitas.add(cita);
                        }
                        filtrarCitas(); // Mostrar todas las citas inicialmente
                    } else {
                        Log.w(TAG, "Error getting documents.", task.getException());
                        Toast.makeText(this, "Error al cargar citas.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void filtrarCitas() {
        String sedeSeleccionada = spinnerSede.getSelectedItem().toString();
        String doctorSeleccionado = spinnerDoctor.getSelectedItem().toString();
        String textoBusqueda = etBuscarCita.getText().toString().trim().toLowerCase(Locale.getDefault());

        listaFiltrada.clear();

        for (Cita cita : listaCitas) {
            boolean coincideSede = sedeSeleccionada.equals("Seleccione Sede") ||
                    cita.getSede().equalsIgnoreCase(sedeSeleccionada);

            boolean coincideDoctor = doctorSeleccionado.equals("Seleccione Doctor") ||
                    cita.getDoctor().equalsIgnoreCase(doctorSeleccionado);

            boolean coincideBusqueda = textoBusqueda.isEmpty() ||
                    cita.getPacienteNombre().toLowerCase(Locale.getDefault()).contains(textoBusqueda);

            if (coincideSede && coincideDoctor && coincideBusqueda) {
                listaFiltrada.add(cita);
            }
        }

        adapter.notifyDataSetChanged();

        if (listaFiltrada.isEmpty()) {
            Toast.makeText(this, "No se encontraron citas con los filtros aplicados", Toast.LENGTH_SHORT).show();
        }
    }
}
