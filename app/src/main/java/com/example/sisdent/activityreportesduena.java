package com.example.sisdent;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;

public class activityreportesduena extends AppCompatActivity {

    private Spinner spinnerSede;
    private EditText etFecha;
    private TextView tvTotalPacientes, tvTotalCitas, tvCitasCompletadas;
    private Button btnExportar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_activityreportesduena);

        // Ajuste visual
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Inicializar vistas
        spinnerSede = findViewById(R.id.spinnerSede);
        etFecha = findViewById(R.id.etFecha);
        tvTotalPacientes = findViewById(R.id.tvTotalPacientes);
        tvTotalCitas = findViewById(R.id.tvTotalCitas);
        tvCitasCompletadas = findViewById(R.id.tvCitasCompletadas);
        btnExportar = findViewById(R.id.btnExportar);

        // 🔹 Cargar sedes (temporal, luego se leerán de Firebase)
        String[] sedes = {"Sede Central", "Sucursal Norte", "Sucursal Sur"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, sedes);
        spinnerSede.setAdapter(adapter);

        // 🔹 Selector de fecha
        etFecha.setOnClickListener(v -> mostrarSelectorFecha());

        // 🔹 Botón Exportar
        btnExportar.setOnClickListener(v -> {
            Toast.makeText(this, "Exportando reporte a PDF...", Toast.LENGTH_SHORT).show();
            // Aquí más adelante añadiremos la función de exportar PDF
        });

        // 🔹 Cargar datos (temporal)
        cargarDatosEjemplo();
    }

    private void mostrarSelectorFecha() {
        final Calendar calendario = Calendar.getInstance();
        int año = calendario.get(Calendar.YEAR);
        int mes = calendario.get(Calendar.MONTH);
        int dia = calendario.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog selectorFecha = new DatePickerDialog(
                this,
                (DatePicker view, int year, int month, int dayOfMonth) ->
                        etFecha.setText(dayOfMonth + "/" + (month + 1) + "/" + year),
                año, mes, dia
        );
        selectorFecha.show();
    }

    // 🔹 Datos temporales de ejemplo (luego los reemplazamos con Firebase)
    private void cargarDatosEjemplo() {
        tvTotalPacientes.setText("124");
        tvTotalCitas.setText("58");
        tvCitasCompletadas.setText("45");
    }
}
