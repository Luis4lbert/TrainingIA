# TrainingIA

App Android de entrenamiento de fuerza para corredores, de uso personal.

## Qué hace la versión 0.3

- Muestra una rutina de tres días y sugiere el que sigue.
- Ilustra cada ejercicio y explica cómo se hace.
- Permite marcar cada serie o el ejercicio completo, con peso y repeticiones.
- Retoma un entrenamiento sin terminar y guarda el historial.
- Ajusta las series según la semana del plan de carrera: carga, descarga, taper o carrera.
- Responde dudas con ChatGPT y propone cambios de rutina, que se aplican solo si los apruebas.

La rutina actual está en
`app/src/main/java/com/fuerza/app/data/InitialRoutine.kt` y se carga una sola vez.

El chat necesita una clave de la API de OpenAI con saldo. Se escribe en la pestaña
Asistente y se guarda cifrada en el teléfono. Nunca la pongas en el código ni en Git.

Siguientes etapas: Garmin Connect y renovación del plan.

## Cómo ejecutarla

1. Abre la carpeta en Android Studio y espera la sincronización de Gradle.
2. Crea un emulador con Android 9 (API 28) o posterior en Device Manager.
3. Elige `app` y presiona Run.

Desde la terminal:

```sh
./gradlew installDebug            # instala en el emulador o teléfono conectado
./gradlew testDebugUnitTest       # corre las pruebas
./gradlew recordRoborazziDebug    # pruebas y capturas en app/build/outputs/roborazzi
```

## Estructura

| Carpeta | Contenido |
| --- | --- |
| `domain` | Modelos y reglas, sin dependencias de Android |
| `data` | Room (SQLite), catálogo de ejercicios y repositorio |
| `di` | Módulo de Hilt |
| `ui` | Pantallas en Compose, con un ViewModel cada una |

Las ilustraciones tienen licencia CC BY-SA 4.0. Consulta [CREDITS.md](CREDITS.md).
