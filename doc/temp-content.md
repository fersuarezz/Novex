# Especificación del Sistema de Gestión Integral de Clubes Deportivos

## 1. Introducción y Descripción General

### 1.1 Nombre del Proyecto
Sistema de Gestión Integral de Clubes Deportivos (IPS2026-PL41)

### 1.2 Descripción del Sistema
Aplicación web para la gestión integral de clubes deportivos que incluye gestión de instalaciones, reservas, bonos, cursos, personal, mantenimiento, cuotas mensuales y auditoría.

### 1.3 Tecnologías Utilizadas
- Java 17
- Spring Boot 4
- JSP + JSTL
- Spring JDBC
- MariaDB
- Docker / Docker Compose

## 2. Características Principales del Sistema

### 2.1 Gestión de Instalaciones
- Mapa en tiempo real del club
- Visualización de estado actual (abierto, cerrado, reservado, en curso, en mantenimiento)
- Filtros por tipo de instalación, estado y reservas del usuario

### 2.2 Sistema de Reservas
- Reservas individuales o grupales
- Límites de reserva por tipo de instalación
- Gestión de límites de 2 horas por tipo de instalación en 24 horas
- Cancelaciones con devolución de bonos

### 2.3 Gestión de Bonos
- Compra de paquetes de usos (5, 10 o 20)
- Descuentos por cantidad y por características personales
- Sistema de descuentos acumulables

### 2.4 Gestión de Cursos
- Creación de cursos con horario, capacidad e instructor
- Sistema de inscripción con lista de espera
- Cancelaciones automáticas cuando hay solapamiento con cursos

### 2.5 Gestión de Personal
- Empleados, equipos de trabajo y jornadas laborales
- Disponibilidad por instalación y equipo
- Solicitudes de permisos y vacaciones
- Cobertura de instalaciones durante los horarios de apertura

### 2.6 Mantenimiento y Incidencias
- Registro y asignación automática de incidencias
- Gestión de órdenes de reparación
- Medición de agua en piscinas con alertas automáticas

### 2.7 Facturación y Cobros
- Generación de recibos mensuales para cursos
- Procesamiento de pagos SEPA direct-debit
- Gestión de devoluciones de recibos
- Reclamaciones de recibos devueltos

### 2.8 Alquileres Empresariales
- Reservas de instalaciones por empresas externas
- Gestión de fianzas y compensaciones
- Cálculo de costes con indemnizaciones

### 2.9 Dashboard y Reportes
- KPIs y gráficas interactivas
- Comparación de datos en diferentes periodos
- Resúmenes económicos, de incidencias, uso de instalaciones y reparaciones

### 2.10 Auditoría
- Registro completo de acciones realizadas en el sistema
- Filtros y exportación de registros de auditoría
- Cuentas de auditor externo con caducidad

## 3. Estructura del Proyecto

### 3.1 Arquitectura MVC
- Controladores (giis.ips.controller)
- Servicios (giis.ips.service)
- Repositorios (giis.ips.repository)
- Dominio (giis.ips.domain)
- Seguridad (giis.ips.security)
- Configuración (giis.ips.config)

### 3.2 Estructura de Directorios
- src/main/java: Código fuente
- src/main/resources: Configuración y scripts SQL
- src/main/webapp/WEB-INF/jsp: Vistas JSP
- src/test/java: Pruebas unitarias y funcionales
- docs: Diagramas y planes de prueba
- Dockerfile, docker-compose.yml: Despliegue

## 4. Requisitos Funcionales Detallados

### 4.1 Gestión de Empleados y Permisos
- Solicitudes de permisos y vacaciones (22 días hábiles de vacaciones)
- Validación de solapamiento con otros permisos
- Verificación de cobertura de instalaciones
- Cancelación de solicitudes antes de ser aprobadas

### 4.2 Disponibilidad de Empleados
- Consulta de disponibilidad por instalación o equipo
- Visualización del estado actual (trabajando, descansando, vacaciones)
- Exclusión de empleados desactivados en cálculos de disponibilidad

### 4.3 Gestión de Equipos de Trabajo
- Creación y gestión de equipos de trabajo
- Asignación de instalaciones a equipos
- Verificación de cobertura durante los próximos 90 días

### 4.4 Gestión de Instalaciones
- Registro de tipos de instalaciones (piscina, cancha, gimnasio)
- Definición de horarios de apertura y cierre
- Gestión de disponibilidad por tipo de instalación

### 4.5 Gestión de Incidencias
- Creación automática de incidencias para mediciones fuera de rango
- Asignación automática basada en disponibilidad del personal
- Registro de transiciones de estado y comentarios
- Gestión de órdenes de reparación

### 4.6 Gestión de Bonos y Reservas
- Compra de bonos con descuentos por cantidad y características personales
- Límites de reserva (máximo 2 horas por tipo de instalación en 24 horas)
- Cancelaciones con devolución de bonos

### 4.7 Gestión de Cursos
- Creación de cursos con horario, capacidad e instructor
- Sistema de inscripción y lista de espera
- Cancelaciones automáticas de reservas que solapen cursos

### 4.8 Facturación y Recibos
- Generación de recibos mensuales para cursos
- Procesamiento de pagos SEPA direct-debit
- Gestión de devoluciones y reclamaciones de recibos

## 5. Requisitos Técnicos

### 5.1 Despliegue
- Docker Compose para despliegue único (base de datos + aplicación)
- Imágenes publicadas en GitHub Container Registry
- Soporte para entornos de desarrollo y producción

### 5.2 Base de Datos
- MariaDB como sistema de gestión de base de datos
- Esquema de base de datos definido en schema.sql
- Datos de muestra en data.sql

### 5.3 Pruebas
- Pruebas unitarias con JUnit 6 y Mockito
- Pruebas funcionales con base de datos (ips_test)
- Cobertura de código con JaCoCo
- Reportes de pruebas en formato HTML

## 6. Documentación Técnica

### 6.1 Diagramas de Base de Datos
- Diagramas drawio (db-01.drawio hasta db-08.drawio)
- Estructura de tablas y relaciones
- Modelos entidad-relación

### 6.2 Planes de Prueba
- Escenarios de prueba detallados
- Casos de uso específicos para cada rol de usuario
- Verificación de comportamiento esperado

### 6.3 Configuración de Bonos
- Archivo passes.yml con tipos y precios de bonos
- Configuración flexible sin necesidad de recompilación

## 7. Información de Desarrollo

### 7.1 Herramientas de Desarrollo
- Maven para construcción y pruebas
- IDE compatible con Java 17 y Maven
- Herramientas de desarrollo disponibles en /dev-tools

### 7.2 Usuarios de Prueba
- Cuenta de administrador: administrador@admin.com (password123)
- Cuentas específicas para diferentes roles (empleados, socios, instructores)
- Configuración de modo de inicio de sesión (DROPDOWN o LOGIN)

## 8. Gestión de Versiones y Despliegue

### 8.1 Imágenes Docker
- Tags: dev, dev-<sha>, stable, versiones específicas
- Publicación automática en GitHub Container Registry
- Soporte para despliegue desde imágenes publicadas

### 8.2 Procesos de Integración Continua
- Workflows en GitHub Actions
- Pruebas automatizadas en cada push/pull request
- Generación y publicación automática de imágenes