// Корневой build-файл: только объявление плагинов, конфигурация — в модуле :app.
plugins {
    alias(libs.plugins.android.application) apply false
    // AGP 9 компилирует Kotlin сам (built-in Kotlin); объявление здесь фиксирует версию KGP.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
