package com.example.sisdent;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.Button;

public class activityduenadashboard extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_duena_dashboard);

        // Referencias a los botones del XML
        Button btnVerPacientes = findViewById(R.id.btnVerPacientes);
        Button btnVerCitas = findViewById(R.id.btnVerCitas);
        Button btnEmpleados = findViewById(R.id.btnEmpleados);
        Button btnReportes = findViewById(R.id.btnReportes);
        Button btnConfiguracion = findViewById(R.id.btnConfiguracion);

        // Listener para el botón "Ver Pacientes"
        btnVerPacientes.setOnClickListener(v -> {
            Intent intent = new Intent(activityduenadashboard.this, VerPacientesActivity.class);
            startActivity(intent);
        });

        // Listener para el botón "Ver Citas"
        btnVerCitas.setOnClickListener(v -> {
            Intent intent = new Intent(activityduenadashboard.this, GestionCitasActivity.class);
            startActivity(intent);
        });

        // Listener para el botón "Empleados"
        btnEmpleados.setOnClickListener(v -> {
            Intent intent = new Intent(activityduenadashboard.this, GestionAdministradorasActivity.class);
            startActivity(intent);
        });

        // Listener para el botón "Reportes"
        btnReportes.setOnClickListener(v -> {
            Intent intent = new Intent(activityduenadashboard.this, activityreportesduena.class);
            startActivity(intent);
        });

        // Listener para el botón "Configuración"
        btnConfiguracion.setOnClickListener(v -> {
            Intent intent = new Intent(activityduenadashboard.this, activityduenaconfiguracion.class);
            startActivity(intent);
        });
    }
}
