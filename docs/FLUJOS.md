# Diagramas de flujo

Estos diagramas representan el comportamiento implementado en la versión actual del repositorio.

## Inicio de la aplicación

```mermaid
flowchart TD
    A[Usuario abre la aplicación] --> B[MainActivity carga preferencias]
    B --> C[Obtiene bloqueo activo]
    C --> D[Verifica servicio de accesibilidad]
    D --> E[Verifica protección de administrador]
    E --> F[Lista aplicaciones con launcher]
    F --> G[Muestra panel administrativo]

    G --> H{¿Administrador autenticado?}
    H -->|No| I[Muestra controles restringidos]
    H -->|Sí| J[Muestra controles administrativos]
```

## Inicio de sesión administrativo

```mermaid
flowchart TD
    A[Usuario pulsa Ingresar como administrador] --> B[Abre diálogo de PIN]
    B --> C[Introduce 4 a 8 dígitos]
    C --> D[PinRepository verifica PIN administrativo]
    D --> E{¿PIN correcto?}
    E -->|No| F[Muestra PIN incorrecto]
    F --> B
    E -->|Sí| G[Habilita sesión administrativa]
    G --> H[Permite activar bloqueo]
    G --> I[Permite listar y clasificar aplicaciones]
    G --> J[Permite activar protección del dispositivo]
```

## Activación del bloqueo

```mermaid
flowchart TD
    A[Administrador inicia sesión] --> B[Activa o desactiva el Switch]
    B --> C[SettingsRepository guarda bloqueo_activo]
    C --> D{¿Bloqueo activo?}
    D -->|Sí| E[AppControlService comienza a exigir autorización]
    D -->|No| F[AppControlService deja de verificar aplicaciones]
```

## Autorización permanente de aplicaciones

```mermaid
flowchart TD
    A[Administrador consulta lista] --> B[Selecciona aplicación]
    B --> C{¿Está marcada como autorizada?}
    C -->|Sí| D[Agrega paquete a apps_allowed]
    C -->|No| E[Elimina paquete de apps_allowed]
    D --> F[SettingsRepository persiste el conjunto]
    E --> F
    F --> G[La lista se actualiza en pantalla]
```

## Supervisión de una aplicación abierta

```mermaid
flowchart TD
    A[AppControlService recibe evento de accesibilidad] --> B{¿Bloqueo activo?}
    B -->|No| C[Finaliza la sesión y cancela verificaciones]
    B -->|Sí| D{¿Hay sesión restringida activa?}

    D -->|Sí| E{¿Continúa la misma aplicación?}
    E -->|Sí| F[No solicitar otro PIN]
    E -->|No| G[Espera 450 ms]
    G --> H[Verifica la aplicación activa]
    H --> I[Cierra la sesión anterior]

    D -->|No| J[Obtiene paquete de la ventana activa]
    J --> K{¿Es paquete esencial?}
    K -->|Sí| L[Permite sin PIN]
    K -->|No| M{¿Está permanentemente autorizada?}
    M -->|Sí| L
    M -->|No| N{¿Tiene autorización temporal?}
    N -->|Sí| L
    N -->|No| O[Programa solicitud después de 150 ms]
```

## Solicitud y validación de PIN

```mermaid
sequenceDiagram
    participant S as AppControlService
    participant A as AuthorizationActivity
    participant P as PinRepository
    participant T as TemporaryAuthorizationManager

    S->>S: Detecta aplicación restringida
    S->>S: Registra solicitud pendiente
    S->>A: Abre pantalla con paquete y nombre

    A->>P: Verifica PIN según tipo de acceso
    alt PIN correcto
        P-->>A: Verdadero
        A->>T: Autoriza paquete temporalmente
        A->>S: Envía broadcast autorizado=true
        S->>S: Valida autorización temporal
        S->>S: Abre/continúa con la aplicación
    else PIN incorrecto o cancelado
        P-->>A: Falso
        A->>S: Envía broadcast autorizado=false
        S->>S: Revoca autorización
        S->>S: Ejecuta acción Inicio
    end

    Note over S,A: La solicitud expira después de 60 segundos
```

## Solicitud de autorización

```mermaid
flowchart TD
    A[Comprobar aplicación] --> B{¿autorizacionEnCurso?}
    B -->|Sí| C[Ignorar nueva solicitud]
    B -->|No| D{¿Paquete necesita autorización?}
    D -->|No| E[Permitir]
    D -->|Sí| F{¿Han pasado menos de 900 ms desde la última solicitud?}
    F -->|Sí| G[Esperar]
    F -->|No| H[Marcar autorización en curso]
    H --> I[Crear temporizador de 60 segundos]
    I --> J{¿Es com.android.settings?}
    J -->|Sí| K[Solicitar PIN administrativo]
    J -->|No| L[Solicitar PIN de aplicación o administrativo]
```

## Cambio de aplicación durante una sesión

```mermaid
flowchart TD
    A[Sesión tiene paquete restringido] --> B[Evento indica otro paquete]
    B --> C[Programa comprobación de salida]
    C --> D[Espera 450 ms]
    D --> E[Lee ventana activa]
    E --> F{¿Cambió a otro paquete válido?}
    F -->|No| G[Continúa sesión]
    F -->|Sí| H[Cierra sesión temporal]
    H --> I[Revoca autorización del paquete anterior]
    I --> J[Comprobación del nuevo paquete]
    J --> K{¿Necesita PIN?}
    K -->|Sí| L[Solicita autorización]
    K -->|No| M[Permite acceso]
```

## Activación de protección del dispositivo

```mermaid
sequenceDiagram
    participant U as Usuario
    participant M as MainActivity
    participant P as ProteccionSistema
    participant DPM as DevicePolicyManager
    participant R as EmpresaDeviceAdminReceiver

    U->>M: Pulsa Activar protección
    M->>P: solicitarActivacion(activity)
    P->>DPM: ACTION_ADD_DEVICE_ADMIN
    DPM-->>U: Solicita confirmación al usuario
    U->>DPM: Confirma o cancela
    DPM->>R: Notifica estado del administrador
    M->>P: Consulta estado al reanudar
```

## Estados principales

```mermaid
stateDiagram-v2
    [*] --> Libre

    Libre --> SesionAdministrativa: PIN administrativo válido
    SesionAdministrativa --> Libre: cerrar sesión

    Libre --> BloqueoActivo: administrador activa bloqueo
    BloqueoActivo --> Libre: administrador desactiva bloqueo

    BloqueoActivo --> SolicitudPIN: aplicación restringida detectada
    SolicitudPIN --> AplicacionTemporal: PIN válido
    SolicitudPIN --> Inicio: PIN inválido/cancelado/timeout
    AplicacionTemporal --> BloqueoActivo: sale de la aplicación

    BloqueoActivo --> Protegido: administra dispositivo activado
    Protegido --> BloqueoActivo: protección retirada desde Android
```
