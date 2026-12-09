# Arquitectura técnica

## Visión general

El proyecto es una aplicación Android nativa escrita en Kotlin. Utiliza Jetpack Compose para las pantallas y SharedPreferences para la configuración persistente.

El control de aplicaciones se realiza mediante un servicio de accesibilidad que observa ventanas cambiantes. Cuando detecta una aplicación no permitida, muestra una pantalla independiente para solicitar PIN.

## Diagrama de componentes

```mermaid
flowchart TD
    subgraph Presentacion
        Main[MainActivity]
        AuthScreen[AuthorizationActivity]
        Theme[ui/theme]
    end

    subgraph Dominio y control
        Service[AppControlService]
        AppManager[AppManager]
        Temp[TemporaryAuthorizationManager]
    end

    subgraph Seguridad
        Pins[PinRepository]
        DeviceAdmin[ProteccionSistema]
        AdminReceiver[EmpresaDeviceAdminReceiver]
    end

    subgraph Persistencia
        Settings[SettingsRepository]
        SharedPreferences[(SharedPreferences)]
    end

    Main --> Settings
    Main --> Pins
    Main --> DeviceAdmin
    Main --> AppManager

    AuthScreen --> Pins
    AuthScreen --> Temp

    Service --> Settings
    Service --> Temp
    Service --> AuthScreen

    Settings --> SharedPreferences
    Pins --> SharedPreferences

    DeviceAdmin --> AdminReceiver
```

## Clases principales

### MainActivity

Actúa como centro administrativo:

- verifica si el servicio de accesibilidad está habilitado;
- valida el PIN administrativo;
- activa o desactiva el bloqueo;
- lista aplicaciones instaladas;
- permite marcar aplicaciones como autorizadas;
- solicita la activación como administrador del dispositivo.

### AuthorizationActivity

Muestra la pantalla de ingreso de PIN:

- para una aplicación usa el PIN de aplicaciones o el PIN administrativo;
- para configuración usa únicamente el PIN administrativo;
- genera una autorización temporal tras la validación;
- devuelve el resultado mediante un broadcast local a la aplicación.

### AppControlService

Es el componente central del bloqueo. Escucha cambios de ventana y:

- determina si el bloqueo está activo;
- identifica paquetes esenciales y el launcher;
- permite aplicaciones registradas permanentemente;
- solicita autorización para aplicaciones restringidas;
- mantiene una aplicación autorizada activa hasta que se produce una salida válida;
- revoca la autorización temporal al cerrar la sesión.

### SettingsRepository

Usa SharedPreferences:

- `bloqueo_activo`: estado global del bloqueo;
- `apps_allowed`: nombres de paquetes autorizados permanentemente.

### PinRepository

Almacena los PIN usando PBKDF2-Hmac-SHA256:

- 120.000 iteraciones;
- sal aleatoria de 16 bytes;
- hash codificado en Base64;
- comparación de los hashes sin comparación directa.

También permite cambiar PIN mediante funciones preparadas, pero actualmente no hay una interfaz completa para ese cambio en `MainActivity`.

### TemporaryAuthorizationManager

Mantiene autorizaciones en memoria:

- aplicaciones temporalmente autorizadas;
- autorización temporal de Configuración;
- no usa temporizadores propios ni persistencia.

La autorización se revoca al cambiar de aplicación, cerrar sesión o reiniciar el servicio.

## Persistencia

```mermaid
erDiagram
    SETTINGS_PREFERENCES {
        boolean bloqueo_activo
        string_set apps_allowed
    }

    PIN_PREFERENCES {
        string pin_admin
        string pin_apps
    }

    TEMPORARY_AUTHORIZATION {
        set aplicaciones_autorizadas
        boolean acceso_configuracion
    }

    SETTINGS_PREFERENCES ||--o{ TEMPORARY_AUTHORIZATION : "influye en"
```

## Seguridad y PIN

### Funcionamiento actual

- los PIN se representan como texto y se reciben desde Compose;
- se generan valores iniciales en el primer inicio;
- se usa PBKDF2 para almacenar los valores;
- el servicio valida PIN también contra el PIN administrativo.

### Riesgos conocidos

- los PIN iniciales están definidos en el código;
- no existe todavía pantalla para cambiarlos;
- los valores temporales viven solo en memoria;
- `QUERY_ALL_PACKAGES` puede requerir aprobación especial según Play Store;
- el uso de accesibilidad puede permitir abuso si la aplicación no se controla adecuadamente;
- `AdminAuth.kt` contiene un PIN maestro de prueba independiente y no debería usarse en producción.

## Observaciones de implementación

- `BootReceiver.kt` contiene lógica de arranque, pero no aparece registrado en `AndroidManifest.xml`.
- `TemporaryAuthorizationManager.obtenerTiempoRestante()` devuelve `0L`; no hay una sesión temporal basada realmente en duración.
- `AppControlService` limita las solicitudes de PIN a intervalos de 900 ms y usa un máximo de 60 segundos para mostrar la pantalla.
- Los modelos de Compose están desacoplados parcialmente: las pantallas contienen lógica de UI y persistencia.

## Tecnologías

- Kotlin.
- Jetpack Compose.
- Material 3.
- Coroutines de Kotlin.
- Android AccessibilityService.
- Android Device Administration.
- SharedPreferences.
- Gradle Kotlin DSL.
