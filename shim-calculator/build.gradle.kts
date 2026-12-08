plugins {
    alias(libs.plugins.kotlinjvm)
}

// Ядро расчёта не зависит от Android: обычный JVM-модуль,
// поэтому юнит-тесты идут без Robolectric и без устройства.
kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation(libs.junit)
}
