# Jesús Martínez Romero

**Desarrollador Web Full Stack** · Acajete, Puebla, México

Ingeniería en Sistemas y Tecnologías de la Información Industrial — BUAP (Sede San José Chiapa), egreso junio 2026.

Desarrollo sistemas completos en producción: desde el modelo de datos hasta la interfaz, con integraciones de APIs de pago, IA y servicios externos.

---

# Scanner Inventario

Aplicación Android nativa para captura de datos en campo mediante lectura de códigos de barras y códigos QR, con sincronización contra una API REST.

Este proyecto demuestra la integración de hardware de captura mediante la cámara del dispositivo desde una aplicación Android nativa, incluyendo manejo de lecturas duplicadas, trabajo sin conexión y sincronización por lotes.

## Qué resuelve

En la captura de inventario en campo aparecen tres problemas principales:

1. **Lecturas repetidas.** Un lector de cámara puede detectar varias veces el mismo código en menos de un segundo. La aplicación implementa una ventana de descarte por código para evitar registros duplicados.

2. **Conectividad intermitente.** Las lecturas se almacenan primero de forma local y posteriormente se sincronizan con el servidor en lotes.

3. **Latencia de decodificación.** El análisis de imágenes se ejecuta en un executor propio, fuera del hilo principal, evitando que la vista previa de la cámara se congele.

---

## Stack tecnológico

### Desarrollo Web

**Backend** · PHP 8 · CodeIgniter 4 · Laravel · MySQL / MariaDB · PostgreSQL · APIs RESTful · Arquitectura MVC

**Frontend** · JavaScript · jQuery · Ajax · HTML5 / CSS3 · Bootstrap · Responsive Design

### Desarrollo Mobile

**Mobile** · Android nativo (Kotlin) · Jetpack Compose · CameraX · ML Kit

### Base de datos y almacenamiento

**Persistencia local** · Room

**Bases de datos** · MySQL · MariaDB · PostgreSQL

### APIs e integraciones

**Integraciones** · Stripe API · Google Drive API · Google OAuth · APIs de IA conversacional · API meteorológica del SMN

**Red** · Retrofit · OkHttp

### Herramientas

**Herramientas** · Git / GitHub (ramas, PRs, code review) · Composer · phpMyAdmin · Node.js · Python (básico)

**Concurrencia** · Kotlin Coroutines · Flow

---

# Scanner Inventario — Arquitectura

La aplicación está organizada en diferentes capas:

```text
ui/          Pantallas Compose y ViewModel
scanner/     Analizador CameraX + ML Kit y control de duplicados
data/        Entidad Room, DAO, cliente Retrofit y repositorio
```

El flujo principal de captura es:

```text
ImageAnalysis
      ↓
BarcodeAnalyzer
      ↓
ML Kit Barcode Scanning
      ↓
Control de lecturas duplicadas
      ↓
Repositorio
      ↓
Room
      ↓
Sincronización por lotes
      ↓
API REST
```

El flujo consiste en que `ImageAnalysis` entrega un frame al analizador. `BarcodeAnalyzer` utiliza ML Kit para detectar el código, después el repositorio persiste la lectura como pendiente en la base de datos local.

Cuando existe conectividad, el sistema envía las lecturas pendientes al servidor en un lote y marca como sincronizadas únicamente aquellas que fueron confirmadas por la API.

---

## Formatos de códigos soportados

La aplicación contempla los siguientes formatos:

* EAN-13
* EAN-8
* Code 128
* Code 39
* UPC-A
* UPC-E
* QR

---

# Proyectos

## Punto de venta con captura por escáner

Sistema POS con control de inventario, generación de códigos QR y detección de lector físico de código de barras mediante entrada tipo HID.

Incluye una aplicación Android nativa desarrollada en Kotlin que utiliza **CameraX** para el flujo de cámara y **ML Kit** para decodificar códigos en tiempo real, sincronizando cada lectura contra el backend.

`CodeIgniter 4` · `MariaDB` · `Kotlin` · `CameraX` · `ML Kit`

---

## Plataforma e-learning con pasarela de pagos

Venta de cursos y eventos en línea mediante **Stripe** y transferencia bancaria.

Gestión de contenido de video mediante **Google Drive API**, utilizando arquitectura de proxy y carga por fragmentos con verificación de integridad.

Incluye inicio de sesión con Google, panel administrativo de usuarios, gestión de accesos, pagos y reportes.

`CodeIgniter 4` · `PHP 8` · `MySQL` · `Stripe` · `Google API`

---

## Dashboard de monitoreo agrícola

Proyecto de investigación VIEP-BUAP.

Incluye módulos CRUD con filtros, carga masiva de Excel/CSV y consultas con subconsultas para obtener el último registro por grupo, como cultivo o parcela.

También integra la API meteorológica del SMN mediante lectura del archivo comprimido por **streaming** utilizando `gzopen` / `gzgets`, evitando agotar la memoria del servidor.

`CodeIgniter 4` · `MariaDB` · `JavaScript`

---

## Sistema de medición espectral HP330

Desarrollado durante prácticas profesionales en el **INAOE**, Laboratorio de Iluminación y Eficiencia Energética.

Permite la captura, visualización y análisis de mediciones espectrales, incluyendo gráficas de respuesta en tiempo real, almacenamiento histórico y generación de reportes.

`CodeIgniter 4` · `MySQL` · `JavaScript` · `PHP`

---

> Varios de estos sistemas fueron entregados a clientes y su código es propiedad de ellos, por lo que no están publicados aquí. Con gusto expongo arquitectura y decisiones técnicas en entrevista.

---

# Contrato de la API

El sistema utiliza una API REST para sincronizar las lecturas almacenadas localmente.

### Endpoint

```http
POST /api/v1/lecturas
```

### Solicitud

```json
{
  "dispositivo_id": "term-04",
  "lecturas": [
    {
      "codigo": "7501055363513",
      "formato": "EAN_13",
      "capturado_en": "2026-08-27T10:14:02Z"
    }
  ]
}
```

### Respuesta esperada

```json
{
  "aceptadas": [
    "7501055363513"
  ],
  "rechazadas": []
}
```

Solo las lecturas devueltas en `aceptadas` se marcan como sincronizadas en el almacenamiento local.

Las lecturas rechazadas permanecen pendientes para el siguiente intento de sincronización.

---

# Cómo ejecutar Scanner Inventario

### 1. Clonar el repositorio

```bash
git clone https://github.com/martinezromelisus-max/scanner-inventario.git
```

### 2. Abrir el proyecto

Abrir la carpeta clonada desde **Android Studio**.

### 3. Configurar la API

Definir la URL del backend en `local.properties`:

```text
API_BASE_URL=https://tu-servidor.com/
```

### 4. Compilar y ejecutar

Compilar el proyecto y ejecutarlo preferentemente en un dispositivo Android físico.

El emulador puede utilizar una cámara virtual, pero para realizar pruebas reales de lectura se recomienda utilizar hardware físico.

### Requisitos

* Android 8.0 (API 26) o superior.
* Android Studio.
* Kotlin.
* Dispositivo Android con cámara para pruebas reales.

---

# Pendientes conocidos

* Soporte NFC como fuente de captura alternativa.
* Reintento con retroceso exponencial en la sincronización.
* Pruebas instrumentadas del analizador.

---

# Certificaciones

* **Version Control (Git & GitHub)** — Meta / Coursera
* **Introduction to Databases for Back-End Development** — Meta / Coursera
* **Programming in Python** — Meta / Coursera
* **Protección de Datos y Privacidad** — Santander Open Academy
* **Constancia de Investigación** — VIEP-BUAP, "Haciendo Ciencia en la BUAP"

---

# Contacto

* **Email:** [martinezromelisus@gmail.com](mailto:martinezromelisus@gmail.com)
* **Teléfono:** 2225338336
* **Ubicación:** Acajete, Puebla, México
* **Disponibilidad:** Trabajo remoto, presencial o reubicación

---

# Licencia

MIT.
