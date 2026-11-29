# Práctica 14 – GPS y Google Maps

Aplicación móvil nativa para Android que permite consultar la ubicación actual, explorar un mapa interactivo y administrar ubicaciones guardadas mediante Google Maps y almacenamiento local.

## Funcionalidades

- Localización GPS y visualización de coordenadas.
- Navegación y controles de zoom en el mapa.
- Creación de marcadores mediante pulsación prolongada.
- Consulta, edición de nombres y eliminación de ubicaciones.
- Persistencia de marcadores con Room y gestión de permisos de ubicación.

## Tecnologías

Kotlin, Jetpack Compose, Material 3, Maps Compose, Google Play Services Location y Room.

## Configuración

Android 8.0 (API 26) o superior, JDK 17 y SDK 35. Requiere Google Play Services y una clave de Maps SDK for Android configurada en `local.properties` como `MAPS_API_KEY`. Este archivo se excluye del control de versiones.
