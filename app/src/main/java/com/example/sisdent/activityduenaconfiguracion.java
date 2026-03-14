package com.example.sisdent;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.firebase.auth.FirebaseAuth;

public class activityduenaconfiguracion extends AppCompatActivity {

    private Switch switchNotificaciones, switchTema;
    private Button btnCerrarSesion;
    private SharedPreferences sharedPreferences;

    private static final String PREFS_NAME = "SisdentPrefs";
    private static final String KEY_NOTIFICACIONES = "notificaciones_enabled";
    private static final String KEY_TEMA_OSCURO = "tema_oscuro_enabled";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_duena_configuracion);

        // Inicializar SharedPreferences
        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        // Referencias a los elementos del layout
        switchNotificaciones = findViewById(R.id.switchNotificaciones);
        switchTema = findViewById(R.id.switchTema);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);

        // Cargar y aplicar las preferencias guardadas
        cargarPreferencias();

        // Listener para activar/desactivar notificaciones
        switchNotificaciones.setOnCheckedChangeListener((buttonView, isChecked) -> {
            guardarPreferencia(KEY_NOTIFICACIONES, isChecked);
            if (isChecked) {
                Toast.makeText(this, "Notificaciones activadas", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Notificaciones desactivadas", Toast.LENGTH_SHORT).show();
            }
        });

        // Listener para cambiar tema (oscuro o claro)
        switchTema.setOnCheckedChangeListener((buttonView, isChecked) -> {
            guardarPreferencia(KEY_TEMA_OSCURO, isChecked);
            if (isChecked) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }
        });

        // Botón para cerrar sesión
        btnCerrarSesion.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(activityduenaconfiguracion.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void cargarPreferencias() {
        boolean notificacionesEnabled = sharedPreferences.getBoolean(KEY_NOTIFICACIONES, true);
        boolean temaOscuroEnabled = sharedPreferences.getBoolean(KEY_TEMA_OSCURO, false);

        switchNotificaciones.setChecked(notificacionesEnabled);
        switchTema.setChecked(temaOscuroEnabled);

        // Aplicar el tema al iniciar la actividad, no solo al cambiarlo
        if (temaOscuroEnabled) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    private void guardarPreferencia(String key, boolean value) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putBoolean(key, value);
        editor.apply();
    }
}
