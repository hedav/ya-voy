# Ya voy

App Android para acompañar un plan de 4 semanas contra el autosabotaje (basado en TCC).
Hecha con el mismo stack que Spur (`nu-ktpj`): Kotlin 2.0 + Jetpack Compose (BOM 2024.09) + Material 3,
WorkManager 2.9.1 y datos guardados en el teléfono (SharedPreferences + JSON). Sin cuentas, sin servidor, sin analíticas.

## Compilar

```bash
./gradlew --offline assembleDebug          # APK en app/build/outputs/apk/debug/app-debug.apk
./gradlew --offline testDebugUnitTest      # tests de la lógica del plan
```

## Estructura

```
app/src/main/java/com/yavoy/app/
  MainActivity.kt          entrada; permiso de notificaciones; compartir/exportar
  Reminders.kt             recordatorio diario (WorkManager) y aviso de fin del temporizador
  data/PlanContent.kt      ← TODO el contenido del plan (semanas, tareas, pasos, distorsiones, preguntas)
  data/PlanLogic.kt        día/semana, tarea de hoy, tareas opcionales, días practicados
  data/Models.kt, Store.kt modelos y guardado JSON
  ui/AppViewModel.kt       estado y acciones (MVVM)
  ui/YaVoyApp.kt           pestañas + pantallas encima + mensaje de celebración
  ui/theme/Theme.kt        paleta salvia / durazno / crema, claro y oscuro
  ui/screens/              Onboarding, Home, Plan, Records, Rescue, Forms (revisión, experimento, notas), Settings
app/src/main/res/values/strings.xml   ← todos los textos de pantallas
```

## Instalar el APK en tu teléfono (paso a paso)

**Descarga directa (ábrelo desde el navegador del celular):**
https://github.com/hedav/ya-voy/releases/latest/download/ya-voy.apk

1. **Descarga el archivo en el teléfono** con el link de arriba (o pásate `ya-voy.apk` por Drive, correo o cable USB).
2. **Ábrelo desde el teléfono.** Toca la notificación de descarga o el archivo `ya-voy.apk` en la app *Archivos*. Si Chrome avisa que *este tipo de archivo puede ser dañino*, toca **Descargar de todas formas**.
3. **Permite instalar apps de esa fuente.** La primera vez, Android dirá algo como
   *"Por tu seguridad, tu teléfono no puede instalar apps desconocidas de esta fuente"*.
   Toca **Configuración** → activa **Permitir de esta fuente** → vuelve atrás.
4. **Instala.** Toca **Instalar**. Si aparece *Google Play Protect* diciendo que la app no es conocida,
   toca **Más detalles → Instalar de todas formas** (es normal: la app no viene de la Play Store).
5. **Ábrela.** Toca **Abrir** o búscala como **Ya voy** en tus apps.
6. **Notificaciones.** En la bienvenida, si eliges *"Sí, recuérdame"*, el teléfono te pedirá permiso: toca **Permitir**.

Para actualizar más adelante: instala el APK nuevo encima del anterior; tus datos se conservan.
(Si alguna vez sale "la app no se instaló" por conflicto de firma, desinstala la anterior primero; eso borra los datos,
así que antes usa *Ajustes → Exportar*.)

### Alternativa con cable (adb)

Con el teléfono en modo desarrollador y *Depuración USB* activada:

```bash
~/Android/Sdk/platform-tools/adb install -r ~/Downloads/ya-voy.apk
```
