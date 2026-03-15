package com.example.sisdent;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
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

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class activityreportesduena extends AppCompatActivity {

    private static final String TAG = "ReportesDuenaActivity";

    private Spinner spinnerSede;
    private EditText etFecha;
    private TextView tvTotalPacientes, tvTotalCitas, tvCitasCompletadas, tvTotalIngresos;
    private Button btnExportar;

    private FirebaseFirestore db;
    private String sedeSeleccionada = "";
    private String fechaSeleccionada = "";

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

        db = FirebaseFirestore.getInstance();

        // Inicializar vistas
        spinnerSede = findViewById(R.id.spinnerSede);
        etFecha = findViewById(R.id.etFecha);
        tvTotalPacientes = findViewById(R.id.tvTotalPacientes);
        tvTotalCitas = findViewById(R.id.tvTotalCitas);
        tvCitasCompletadas = findViewById(R.id.tvCitasCompletadas);
        tvTotalIngresos = findViewById(R.id.tvTotalIngresos);
        btnExportar = findViewById(R.id.btnExportar);

        // Configurar selector de fecha por defecto a HOY
        fechaSeleccionada = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        // Mostrar la fecha en formato legible en el EditText (ej: 14/03/2026)
        String fechaDisplay = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
        etFecha.setText(fechaDisplay);

        // Configurar sedes desde arrays.xml
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.sedes_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSede.setAdapter(adapter);

        // Listeners para recargar datos cuando cambian los filtros
        spinnerSede.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                sedeSeleccionada = parent.getItemAtPosition(position).toString();
                if (!sedeSeleccionada.equals("Seleccione Sede") && !fechaSeleccionada.isEmpty()) {
                    cargarDatosDesdeFirestore();
                } else {
                    limpiarResumen();
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        etFecha.setOnClickListener(v -> mostrarSelectorFecha());

        // Botón Exportar (Fase 3: Exportación real a PDF)
        btnExportar.setOnClickListener(v -> {
            if (sedeSeleccionada.isEmpty() || sedeSeleccionada.equals("Seleccione Sede")) {
                Toast.makeText(this, "Por favor, seleccione una Sede primero", Toast.LENGTH_SHORT).show();
                return;
            }
            if (fechaSeleccionada.isEmpty()) {
                Toast.makeText(this, "Por favor, seleccione una Fecha", Toast.LENGTH_SHORT).show();
                return;
            }
            
            String pacientesStr = tvTotalPacientes.getText().toString();
            String citasStr = tvTotalCitas.getText().toString();
            String ingresosStr = tvTotalIngresos.getText().toString();
            
            if (pacientesStr.equals("Cargando...") || pacientesStr.equals("0") && ingresosStr.equals("S/ 0.00")) {
                 Toast.makeText(this, "No hay datos para exportar de este día", Toast.LENGTH_SHORT).show();
                 return;
            }

            exportarPDF(sedeSeleccionada, etFecha.getText().toString(), pacientesStr, citasStr, ingresosStr);
        });
    }

    private void mostrarSelectorFecha() {
        final Calendar calendario = Calendar.getInstance();
        int anio = calendario.get(Calendar.YEAR);
        int mes = calendario.get(Calendar.MONTH);
        int dia = calendario.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog selectorFecha = new DatePickerDialog(
                this,
                (DatePicker view, int year, int month, int dayOfMonth) -> {
                    // Actualizar variable para búsqueda en Firestore (yyyy-MM-dd)
                    fechaSeleccionada = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, (month + 1), dayOfMonth);
                    // Mostrar en el EditText (dd/MM/yyyy)
                    String display = String.format(Locale.getDefault(), "%02d/%02d/%04d", dayOfMonth, (month + 1), year);
                    etFecha.setText(display);
                    
                    if (!sedeSeleccionada.equals("Seleccione Sede") && !sedeSeleccionada.isEmpty()) {
                        cargarDatosDesdeFirestore();
                    }
                },
                anio, mes, dia
        );
        selectorFecha.show();
    }

    private void cargarDatosDesdeFirestore() {
        tvTotalPacientes.setText("Cargando...");
        tvTotalIngresos.setText("S/ 0.00");
        tvTotalCitas.setText("...");
        tvCitasCompletadas.setText("...");

        // 1. Consultar Pacientes e Ingresos
        db.collection("pacientes")
                .whereEqualTo("sede", sedeSeleccionada)
                .whereEqualTo("fecha_registro", fechaSeleccionada)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int totalPacientes = queryDocumentSnapshots.size();
                    tvTotalPacientes.setText(String.valueOf(totalPacientes));

                    double totalIngresos = 0.0;
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            if (document.contains("pago")) {
                                Object montoObj = document.get("pago.monto");
                                if (montoObj instanceof Number) {
                                    totalIngresos += ((Number) montoObj).doubleValue();
                                }
                            }
                        } catch (Exception e) {
                            Log.w(TAG, "Error calculando ingresos", e);
                        }
                    }
                    tvTotalIngresos.setText(String.format(Locale.getDefault(), "S/ %.2f", totalIngresos));
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error al cargar pacientes", e);
                    Toast.makeText(this, "Error al obtener datos", Toast.LENGTH_SHORT).show();
                });

        // 2. Consultar Citas Programadas
        db.collection("citas")
                .whereEqualTo("sede", sedeSeleccionada)
                .whereEqualTo("fecha", fechaSeleccionada)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    int totalCitas = queryDocumentSnapshots.size();
                    tvTotalCitas.setText(String.valueOf(totalCitas));
                    // Nota: "Citas completadas" requeriría un campo 'estado' en la colección citas.
                    // Por ahora mostramos una raya u omitimos esta lógica compleja si no existe.
                    tvCitasCompletadas.setText("-"); 
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error al cargar citas", e));
    }

    private void limpiarResumen() {
        tvTotalPacientes.setText("0");
        tvTotalCitas.setText("0");
        tvCitasCompletadas.setText("0");
        tvTotalIngresos.setText("S/ 0.00");
    }

    private void exportarPDF(String sede, String fechaDisplay, String totalPacientes, String totalCitas, String totalIngresos) {
        android.graphics.pdf.PdfDocument pdfDocument = new android.graphics.pdf.PdfDocument();
        // Crear una página A4 (aprox 595 x 842 puntos en estándar pdf a 72dpi)
        android.graphics.pdf.PdfDocument.PageInfo pageInfo = new android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create();
        android.graphics.pdf.PdfDocument.Page page = pdfDocument.startPage(pageInfo);

        android.graphics.Canvas canvas = page.getCanvas();
        android.graphics.Paint paint = new android.graphics.Paint();

        // Color corporativo (ej: Azul de Sisdent) y título
        paint.setColor(android.graphics.Color.parseColor("#1B5E20")); // Un color oscuro
        paint.setTextSize(26);
        paint.setFakeBoldText(true);
        canvas.drawText("SISDENT - REPORTE GERENCIAL", 50, 80, paint);

        // Línea separadora
        paint.setStrokeWidth(2);
        canvas.drawLine(50, 100, 545, 100, paint);

        // Datos del filtro
        paint.setColor(android.graphics.Color.BLACK);
        paint.setTextSize(16);
        paint.setFakeBoldText(false);
        canvas.drawText("Sede Auditada: " + sede, 50, 140, paint);
        canvas.drawText("Fecha del Reporte: " + fechaDisplay, 50, 170, paint);
        canvas.drawText("Generado el: " + new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(new Date()), 50, 200, paint);

        // Cuadro de Resultados
        paint.setStyle(android.graphics.Paint.Style.STROKE);
        paint.setStrokeWidth(1);
        paint.setColor(android.graphics.Color.DKGRAY);
        canvas.drawRect(50, 240, 500, 380, paint); // Dibujar rectángulo bordeado

        paint.setStyle(android.graphics.Paint.Style.FILL);
        paint.setColor(android.graphics.Color.BLACK);
        paint.setFakeBoldText(true);
        canvas.drawText("RESULTADOS OPERATIVOS Y FINANCIEROS", 60, 270, paint);
        
        paint.setFakeBoldText(false);
        paint.setTextSize(18);
        canvas.drawText("• Total Pacientes Atendidos: " + totalPacientes, 70, 310, paint);
        canvas.drawText("• Total Citas Programadas: " + totalCitas, 70, 340, paint);
        
        // Ingresos en negrita y grande
        paint.setFakeBoldText(true);
        paint.setColor(android.graphics.Color.parseColor("#D32F2F")); // Rojo oscuro
        canvas.drawText("• INGRESOS TOTALES: " + totalIngresos, 70, 370, paint);

        // Pie de página
        paint.setColor(android.graphics.Color.GRAY);
        paint.setTextSize(12);
        paint.setFakeBoldText(false);
        canvas.drawText("Este documento es generado automáticamente por el Sistema Sisdent y tiene validez interna.", 50, 800, paint);

        pdfDocument.finishPage(page);

        // Guardar físicamente en Descargas (Downloads)
        java.io.File file = new java.io.File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS),
                "Sisdent_Reporte_" + sede.replace(" ", "") + "_" + fechaSeleccionada + ".pdf");
        try {
            pdfDocument.writeTo(new java.io.FileOutputStream(file));
            Toast.makeText(this, "✅ Reporte guardado en Descargas: " + file.getName(), Toast.LENGTH_LONG).show();
        } catch (java.io.IOException e) {
            Log.e(TAG, "Error escribiendo PDF", e);
            Toast.makeText(this, "❌ Error al guardar PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            pdfDocument.close();
        }
    }
}
