# Bloqueo de Aplicaciones para Android

Aplicación empresarial desarrollada en Kotlin con Jetpack Compose para controlar qué aplicaciones pueden abrirse en un dispositivo administrado.

## Propósito

Permitir que un administrador de una empresa:

- active o desactive el bloqueo;
- seleccione las aplicaciones autorizadas;
- proteja el dispositivo como administrador Android;
- habilite el control mediante el servicio de accesibilidad;
- solicite un PIN al intentar abrir una aplicación restringida o la configuración del sistema.

## Requisitos

- Android 7.0 (API 24) o superior.
- Android Studio con soporte para Gradle Kotlin DSL.
- SDK de Android 37.
- Permiso de servicio de accesibilidad habilitado manualmente.
- Permiso de administrador del dispositivo, opcional pero recomendado para reducir desinstalaciones directas.

## Ejecución

1. Abrir el proyecto con Android Studio.
2. Sincronizar Gradle.
3. Ejecutar la aplicación en un dispositivo físico o emulador.
4. Iniciar sesión con el PIN administrativo.
5. Activar el servicio de accesibilidad desde el panel de Android.
6. Si se desea, activar la protección de administrador del dispositivo.
7. Activar el control de bloqueo y seleccionar las aplicaciones permitidas.

## PIN inicial de pruebas

`PinRepository` crea inicialmente dos PIN, usados únicamente como valores de prueba:

- PIN de administrador: `1829`
- PIN de aplicaciones: `2684`

Estos valores deben sustituirse por un mecanismo seguro de alta/cambio antes de usar la aplicación en producción. Consulte [Administración de PIN](docs/ARQUITECTURA.md#seguridad-y-pines).

## Arquitectura resumida

```mermaid
flowchart LR
    Usuario[Usuario] --> Main[MainActivity]
    Usuario --> Autorizacion[AuthorizationActivity]

    Main --> Settings[SettingsRepository]
    Main --> Pins[PinRepository]
    Main --> Proteccion[ProteccionSistema]

    Autorizacion --> Pins
    Autorizacion --> Temporal[TemporaryAuthorizationManager]

    Accesibilidad[AppControlService] --> Settings
    Accesibilidad --> Temporal
    Accesibilidad --> AppManager
    Accesibilidad --> Autorizacion
```

La documentación detallada se encuentra en:

- [Arquitectura del sistema](docs/ARQUITECTURA.md)
- [Diagramas de flujo](docs/FLUJOS.md)

## Estructura principal

- `MainActivity.kt`: interfaz administrativa y configuración.
- `AuthorizationActivity.kt`: captura y valida el PIN de acceso.
- `AppControlService.kt`: supervisa las aplicaciones activas mediante accesibilidad.
- `SettingsRepository.kt`: guarda bloqueo activo y aplicaciones permitidas.
- `PinRepository.kt`: administra y verifica PIN mediante PBKDF2.
- `TemporaryAuthorizationManager.kt`: conserva autorizaciones temporales en memoria.
- `ProteccionSistema.kt`: activa el administrador del dispositivo.
- `EmpresaDeviceAdminReceiver.kt`: receptor de administración del dispositivo.

## Permisos y servicios Android

- `QUERY_ALL_PACKAGES` para listar aplicaciones y consultar sus nombres.
- Servicio de accesibilidad para observar cambios de ventana.
- Administrador del dispositivo para solicitar protección contra desinstalación.

## Advertencia de uso

Esta aplicación utiliza el servicio de accesibilidad y privilegios administrativos. Debe solicitar consentimientos claros, informar al usuario y cumplir las políticas de Play Store, privacidad laboral y legislación aplicable.
