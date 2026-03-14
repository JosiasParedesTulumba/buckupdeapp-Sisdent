// Top-level build file where you can add configuration options common to all sub-projects/modules.

plugins {
    // Plugin base de Android para módulos de aplicación
    alias(libs.plugins.android.application) apply false

    // Plugin de servicios de Google (Firebase, Maps, etc.)
    alias(libs.plugins.google.gms.google.services) apply false
}

// Eliminamos 'buildscript' y 'allprojects', ya que el manejo actual se hace desde plugins {} y settings.gradle.kts

tasks.register<Delete>("clean") {
    delete(rootProject.buildDir)
}
