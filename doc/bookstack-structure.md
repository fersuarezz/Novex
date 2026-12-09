# Estructura de Documentación para Bookstack

## 1. Estructura General del Contenido

### 1.1 Carpeta Principal: "Sistema de Gestión Integral de Clubes Deportivos"

#### 1.1.1 Introducción
- **Archivo**: intro.md
- **Contenido**: Descripción general, objetivos y alcance del sistema
- **Sección en Bookstack**: Introducción

#### 1.1.2 Arquitectura del Sistema
- **Archivo**: architecture.md
- **Contenido**: Arquitectura MVC, tecnologías utilizadas, estructura del proyecto
- **Sección en Bookstack**: Arquitectura y Tecnologías

#### 1.1.3 Requisitos Funcionales
- **Archivo**: requirements.md
- **Contenido**: Descripción detallada de todas las funcionalidades principales
- **Sección en Bookstack**: Requisitos del Sistema

## 2. Secciones por Módulos Funcionales

### 2.1 Gestión de Instalaciones
- **Archivo**: facilities.md
- **Contenido**: Mapa de instalaciones, estado actual, filtros y visualización
- **Sección en Bookstack**: Instalaciones

### 2.2 Sistema de Reservas
- **Archivo**: bookings.md
- **Contenido**: Proceso de reserva, límites, cancelaciones, gestión de grupos
- **Sección en Bookstack**: Reservas

### 2.3 Gestión de Bonos y Pagos
- **Archivo**: passes.md
- **Contenido**: Compra de bonos, descuentos, sistema de usos
- **Sección en Bookstack**: Bonos y Pagos

### 2.4 Gestión de Cursos
- **Archivo**: courses.md
- **Contenido**: Creación de cursos, inscripciones, listas de espera
- **Sección en Bookstack**: Cursos

### 2.5 Gestión de Personal
- **Archivo**: staff.md
- **Contenido**: Empleados, equipos de trabajo, disponibilidad, permisos
- **Sección en Bookstack**: Personal

### 2.6 Mantenimiento e Incidencias
- **Archivo**: maintenance.md
- **Contenido**: Registro y asignación de incidencias, órdenes de reparación
- **Sección en Bookstack**: Mantenimiento

### 2.7 Facturación y Cobros
- **Archivo**: billing.md
- **Contenido**: Generación de recibos, procesamiento SEPA, devoluciones
- **Sección en Bookstack**: Facturación

### 2.8 Alquileres Empresariales
- **Archivo**: rentals.md
- **Contenido**: Reservas para empresas, fianzas, compensaciones
- **Sección en Bookstack**: Alquileres

### 2.9 Dashboard y Reportes
- **Archivo**: dashboard.md
- **Contenido**: KPIs, gráficas interactivas, comparaciones de datos
- **Sección en Bookstack**: Dashboard

### 2.10 Auditoría
- **Archivo**: audit.md
- **Contenido**: Registro de acciones, filtros, exportación, cuentas externas
- **Sección en Bookstack**: Auditoría

## 3. Documentación Técnica

### 3.1 Despliegue y Configuración
- **Archivo**: deployment.md
- **Contenido**: Docker, instalación, configuración de entornos
- **Sección en Bookstack**: Despliegue

### 3.2 Base de Datos
- **Archivo**: database.md
- **Contenido**: Diagramas, esquema, relaciones entre tablas
- **Sección en Bookstack**: Base de Datos

### 3.3 Pruebas y Validación
- **Archivo**: testing.md
- **Contenido**: Planes de prueba, casos de uso, cobertura de código
- **Sección en Bookstack**: Pruebas

### 3.4 Desarrollo y Herramientas
- **Archivo**: development.md
- **Contenido**: Entorno de desarrollo, herramientas, usuarios de prueba
- **Sección en Bookstack**: Desarrollo

## 4. Guías de Usuario

### 4.1 Manual de Usuario por Roles
- **Archivo**: user-guide-admin.md
- **Contenido**: Guía completa para administradores
- **Sección en Bookstack**: Usuarios Administradores

- **Archivo**: user-guide-member.md
- **Contenido**: Guía para socios
- **Sección en Bookstack**: Usuarios Socios

- **Archivo**: user-guide-employee.md
- **Contenido**: Guía para empleados
- **Sección en Bookstack**: Usuarios Empleados

- **Archivo**: user-guide-auditor.md
- **Contenido**: Guía para auditores externos
- **Sección en Bookstack**: Auditores Externos

## 5. Anexos

### 5.1 Configuración de Bonos
- **Archivo**: passes-config.md
- **Contenido**: Archivo passes.yml, tipos y precios de bonos
- **Sección en Bookstack**: Configuración de Bonos

### 5.2 Gestión de Versiones
- **Archivo**: versioning.md
- **Contenido**: Imágenes Docker, tags, procesos CI/CD
- **Sección en Bookstack**: Versionado

### 5.3 Solución de Problemas
- **Archivo**: troubleshooting.md
- **Contenido**: Errores comunes, soluciones y contactos
- **Sección en Bookstack**: Solución de Problemas

## 6. Estructura de Imágenes y Recursos

### 6.1 Capturas de Pantalla
- **Ruta**: docs/screenshots/
- **Archivos**: login.png, map.png, booking.png, passes.png, courses.png, availability.png, dashboard.png, audit-log.png
- **Uso**: Incluir en las secciones correspondientes para demostrar funcionalidades

### 6.2 Diagramas de Base de Datos
- **Ruta**: docs/db-*.drawio
- **Archivos**: db-01.drawio hasta db-08.drawio
- **Uso**: Incluir en la sección de Base de Datos

## 7. Recomendaciones para Bookstack

### 7.1 Navegación
- Crear un índice general al inicio del libro
- Usar etiquetas y categorías para facilitar búsqueda
- Establecer una jerarquía clara de secciones y subsecciones

### 7.2 Formato
- Utilizar encabezados jerárquicos (##, ###, ####)
- Incluir listas con viñetas para mejor lectura
- Usar código en bloques para ejemplos técnicos
- Agregar tablas para comparaciones de datos

### 7.3 Integración
- Incluir referencias cruzadas entre secciones relacionadas
- Añadir capturas de pantalla donde sea relevante
- Mantener el contenido actualizado con las últimas versiones del sistema