# ENFA — Entregas y Envíos

Dos apps Android para un servicio de reparto local, reconstruidas a partir de las versiones que estuvieron en uso:

- **ENFA Sucursales** (`app-sucursal`): cada sucursal registra sus datos y publica solicitudes de **"Quiero un envío"** (se recoge en la sucursal y se cobra al cliente) o **"Del punto 1 al punto 2"** (se recoge en un lugar y se entrega en otro). Ve en tiempo real cuándo un repartidor tomó su pedido.
- **ENFA Repartidores** (`app-repartidor`): ve los pedidos disponibles, los acepta, avisa a la sucursal por WhatsApp o llamada, abre la dirección en el mapa y marca el pedido como entregado. Recibe una notificación cuando llega un pedido nuevo.

## Qué cambió frente a la versión original

| Versión original (2024) | Esta versión |
| --- | --- |
| Java con Activities y XML, toda la lógica en la Activity | Kotlin, Jetpack Compose, MVVM y Hilt |
| Al aceptar, el pedido **se borraba** de Firebase: no quedaba historial | El pedido cambia de estado: pendiente → en camino → entregado (o cancelado) |
| Dos repartidores podían tomar el mismo pedido | **Transacción** de Firebase: solo uno gana y el otro recibe "ya lo tomó otro repartidor" |
| La sucursal no sabía si alguien tomó su pedido | La sucursal ve el estado y el nombre del repartidor en tiempo real |
| Base de datos abierta a cualquiera | Sesión anónima de Firebase y **reglas de seguridad** por rol (`database.rules.json`) |
| El teléfono se sacaba cortando texto (`substring(10)`) | Modelo tipado y validación de teléfono y monto, con pruebas |
| Sin validaciones ni manejo de errores de red | Validación por campo, mensajes claros y modo sin conexión |

## Arquitectura

```
core/            Módulo compartido (sin UI)
  modelo/          Pedido, Sucursal, Repartidor, estados, ValidadorPedido, Telefono, Formatos
  datos/           PedidosRepository + FirebasePedidosRepository (Realtime Database), sesión anónima
  di/              Módulos de Hilt
app-sucursal/    Inicio, datos de la sucursal y formulario de solicitud
app-repartidor/  Disponibles, Mis pedidos, perfil y notificaciones
```

Las dos apps comparten el mismo modelo y repositorio desde `core`, así no se repite la lógica de negocio. Los ViewModels solo conocen interfaces, por eso las pruebas usan repositorios falsos y no necesitan Firebase.

## Tecnologías

Kotlin · Jetpack Compose · Material 3 · MVVM (`ViewModel` + `StateFlow`) · Hilt · Coroutines y Flow (`callbackFlow`) · Firebase Realtime Database con persistencia sin conexión · Firebase Auth (anónimo) · DataStore · Navigation Compose · JUnit + kotlinx-coroutines-test

## Cómo correrlo

1. Crea un proyecto en [Firebase](https://console.firebase.google.com) y agrega **dos apps Android**: `com.enfa.sucursal` y `com.enfa.repartidor`.
2. Descarga `google-services.json` y copia el mismo archivo en `app-sucursal/` y en `app-repartidor/`. Está en `.gitignore`: no lo subas.
3. En Firebase activa **Authentication > Anónimo** y crea una **Realtime Database**.
4. Pega el contenido de `database.rules.json` en **Realtime Database > Reglas** y publica.
5. Abre la carpeta en Android Studio (JDK 17), sincroniza y corre cada app.
6. Pruebas: `./gradlew test`.

## Siguientes pasos

- Notificaciones push con Firebase Cloud Messaging y una Cloud Function, para avisar aunque la app esté cerrada (hoy avisa mientras está abierta, como la original).
- Inicio de sesión real (teléfono o correo) en lugar de sesión anónima.
- Cálculo de ruta y distancia con la API de Google Maps.
