# ENFA — Entregas y Envíos

Dos apps Android para un servicio de reparto local, reconstruidas a partir de las versiones que estuvieron en uso:

- **ENFA Sucursales** (`app-sucursal`): cada sucursal registra sus datos y publica solicitudes de **"Quiero un envío"** (se recoge en la sucursal y se cobra al cliente) o **"Del punto 1 al punto 2"** (se recoge en un lugar y se entrega en otro). Ve en tiempo real cuándo un repartidor tomó su pedido.
- **ENFA Repartidores** (`app-repartidor`): recibe una notificación cuando hay un pedido nuevo, lo acepta, avisa a la sucursal por WhatsApp o llamada, abre la ruta en Google Maps y marca el pedido como entregado.

## Funciones

- Cuentas con **correo y contraseña**, registro y recuperación de contraseña.
- Pedidos en **tiempo real** con Firebase Realtime Database, también **sin conexión**: se guardan y se envían al volver la señal.
- **Aceptación segura:** una transacción evita que dos repartidores tomen el mismo pedido.
- **Estados del pedido:** esperando repartidor → en camino → entregado, o cancelado por la sucursal.
- **Notificaciones push** con Firebase Cloud Messaging y una Cloud Function, aunque la app esté cerrada.
- **Cómo llegar:** ruta de recolección a entrega en Google Maps, sin llave de API.
- Validación de cada campo: teléfono de 10 dígitos, montos como `$1,250.50`, descripciones de hasta 300 caracteres.

## Qué cambió frente a la versión original

| Versión original (2024) | Esta versión |
| --- | --- |
| Java con Activities y XML, toda la lógica en la Activity | Kotlin, Jetpack Compose, MVVM y Hilt, en módulos |
| Al aceptar, el pedido **se borraba** de Firebase: no quedaba historial | El pedido cambia de estado y queda el historial |
| Dos repartidores podían tomar el mismo pedido | **Transacción** de Firebase: solo uno gana |
| La sucursal no sabía si alguien tomó su pedido | Ve el estado y el nombre del repartidor en tiempo real |
| Sin cuentas; base de datos abierta a cualquiera | Login con correo y **reglas de seguridad** por rol (`database.rules.json`) |
| Avisos solo con la app abierta | **Push** con Cloud Messaging y una Cloud Function |
| El teléfono se sacaba cortando texto (`substring(10)`) | Modelo tipado y validaciones con pruebas |

## Arquitectura

```
core/            Lógica compartida, sin interfaz
  modelo/          Pedido, Sucursal, Repartidor, estados, validaciones, Telefono, Mapas, Formatos
  datos/           PedidosRepository y SesionRepository con Firebase
core-ui/         Interfaz compartida: tema de ENFA, logo e inicio de sesión
app-sucursal/    Inicio, datos de la sucursal y formulario de solicitud
app-repartidor/  Disponibles, Mis pedidos y perfil
functions/       Cloud Function que manda el aviso push (Node.js)
```

Las dos apps usan el mismo modelo, repositorios e inicio de sesión. Los ViewModels solo conocen interfaces, así que las pruebas usan repositorios falsos y no necesitan Firebase.

## Tecnologías

Kotlin · Jetpack Compose · Material 3 · MVVM (`ViewModel` + `StateFlow`) · Hilt · Coroutines y Flow (`callbackFlow`) · Firebase Realtime Database · Firebase Auth · Firebase Cloud Messaging · Cloud Functions (Node.js 20) · DataStore · Navigation Compose · JUnit + kotlinx-coroutines-test · GitHub Actions

## Cómo correrlo

1. Crea un proyecto en [Firebase](https://console.firebase.google.com) y agrega **dos apps Android**: `com.enfa.sucursal` y `com.enfa.repartidor`.
2. Descarga `google-services.json` y copia el mismo archivo en `app-sucursal/` y en `app-repartidor/`. Está en `.gitignore`: no lo subas.
3. En **Authentication**, activa el proveedor **Correo electrónico/contraseña**.
4. Crea una **Realtime Database**.
5. Abre la carpeta en Android Studio (JDK 17), sincroniza y corre cada app.

### Reglas y notificaciones (Firebase CLI)

```bash
npm install -g firebase-tools
firebase login
firebase use --add            # elige tu proyecto
firebase deploy --only database   # publica database.rules.json
cd functions && npm install && cd ..
firebase deploy --only functions  # requiere el plan Blaze de Firebase
```

Sin la Cloud Function las apps funcionan igual; el repartidor solo ve el aviso de pedidos nuevos con la app abierta.

## Pruebas

```bash
./gradlew test
```

GitHub Actions corre las pruebas en cada push con una configuración de Firebase de prueba (`.github/ci/`), sin tocar ningún proyecto real.

## Siguiente paso

Separar roles en el servidor: hoy cualquier cuenta puede entrar a las dos apps. Con *custom claims* de Firebase se puede limitar qué cuentas son sucursal y cuáles repartidor.

## Licencia

[MIT](LICENSE)
