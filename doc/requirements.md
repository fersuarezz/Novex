# Requisitos Funcionales del Sistema

## Visión General

Los requisitos funcionales describen las funcionalidades que debe proporcionar el sistema para satisfacer las necesidades del usuario. Estos requisitos están organizados por módulos para facilitar su comprensión y desarrollo.

## 1. Gestión de Instalaciones

### 1.1 Mapa de Instalaciones
- Mostrar un mapa interactivo del club con todas las instalaciones
- Visualización del estado actual de cada instalación (abierto, cerrado, reservado, en curso, en mantenimiento)
- Filtros por tipo de instalación, estado y reservas del usuario

### 1.2 Gestión de Tipos de Instalaciones
- Registro de tipos de instalaciones (piscina, cancha, gimnasio)
- Definición de horarios de apertura y cierre para cada tipo
- Gestión de disponibilidad por tipo de instalación

## 2. Sistema de Reservas

### 2.1 Reservas Individuales o Grupales
- Creación de reservas individuales o grupales
- Visualización del estado actual de las instalaciones antes de hacer una reserva
- Gestión de límites de reserva por tipo de instalación

### 2.2 Límites de Reserva
- Límites de 2 horas por tipo de instalación en 24 horas
- Sistema de gestión de disponibilidad para evitar solapamientos
- Notificación al usuario cuando no se puede realizar una reserva

### 2.3 Cancelaciones de Reservas
- Cancelación de reservas con devolución de bonos
- Validación de fechas y horarios antes de permitir cancelaciones
- Registro de las cancelaciones en el sistema de auditoría

## 3. Gestión de Bonos

### 3.1 Compra de Bonos
- Compra de paquetes de usos (5, 10 o 20)
- Sistema de descuentos por cantidad y características personales
- Visualización del saldo actual de bonos del usuario

### 3.2 Sistema de Descuentos
- Descuentos acumulables por cantidad de bonos comprados
- Descuentos basados en características personales (edad, tipo de membresía)
- Aplicación automática de descuentos al momento de la compra

## 4. Gestión de Cursos

### 4.1 Creación de Cursos
- Creación de cursos con horario, capacidad e instructor
- Definición de fechas y horarios de inicio y fin
- Asignación de instructor a cada curso

### 4.2 Sistema de Inscripción
- Sistema de inscripción con lista de espera
- Notificación automática de inscripciones aceptadas o en lista de espera
- Gestión de cupos disponibles para cada curso

### 4.3 Cancelaciones Automáticas
- Cancelaciones automáticas cuando hay solapamiento con cursos
- Notificación al usuario sobre cancelaciones por solapamiento
- Registro de las cancelaciones en el sistema de auditoría

## 5. Gestión de Personal

### 5.1 Empleados y Equipos de Trabajo
- Registro de empleados con información personal y roles
- Creación y gestión de equipos de trabajo
- Asignación de instalaciones a equipos de trabajo

### 5.2 Disponibilidad de Empleados
- Consulta de disponibilidad por instalación o equipo
- Visualización del estado actual (trabajando, descansando, vacaciones)
- Exclusión de empleados desactivados en cálculos de disponibilidad

### 5.3 Solicitudes de Permisos y Vacaciones
- Solicitudes de permisos y vacaciones (22 días hábiles de vacaciones)
- Validación de solapamiento con otros permisos
- Verificación de cobertura de instalaciones
- Cancelación de solicitudes antes de ser aprobadas

### 5.4 Cobertura de Instalaciones
- Verificación de cobertura durante los próximos 90 días
- Gestión de cubrir instalaciones durante horarios de apertura
- Sistema para notificar cuando hay falta de cobertura

## 6. Mantenimiento e Incidencias

### 6.1 Registro de Incidencias
- Registro y asignación automática de incidencias
- Creación automática de incidencias para mediciones fuera de rango
- Gestión de órdenes de reparación

### 6.2 Asignación Automática
- Asignación automática basada en disponibilidad del personal
- Registro de transiciones de estado y comentarios
- Seguimiento completo de las incidencias desde su creación hasta resolución

### 6.3 Medición de Agua en Piscinas
- Medición automática de niveles de agua en piscinas
- Alertas automáticas cuando el nivel está fuera del rango normal
- Registro histórico de mediciones

## 7. Facturación y Cobros

### 7.1 Generación de Recibos
- Generación de recibos mensuales para cursos
- Detalle completo de conceptos facturados
- Visualización de estado de pagos (pendiente, pagado, rechazado)

### 7.2 Procesamiento SEPA Direct-Debit
- Procesamiento de pagos mediante SEPA direct-debit
- Gestión de errores en el procesamiento de pagos
- Registro completo de transacciones financieras

### 7.3 Gestión de Devoluciones y Reclamaciones
- Gestión de devoluciones de recibos
- Reclamaciones de recibos devueltos
- Seguimiento de reclamaciones hasta su resolución

## 8. Alquileres Empresariales

### 8.1 Reservas para Empresas Externas
- Reservas de instalaciones por empresas externas
- Gestión de fianzas y compensaciones
- Cálculo de costes con indemnizaciones

### 8.2 Gestión de Fianzas
- Registro de fianzas requeridas para alquileres
- Gestión de compensaciones cuando hay daños
- Cálculo automático de costes según tipo de instalación y duración

## 9. Dashboard y Reportes

### 9.1 KPIs y Gráficas Interactivas
- KPIs y gráficas interactivas para diferentes métricas
- Comparación de datos en diferentes periodos
- Resúmenes económicos, de incidencias, uso de instalaciones y reparaciones

### 9.2 Visualización de Datos
- Gráficas dinámicas con capacidad de filtrado
- Exportación de reportes en múltiples formatos
- Personalización de dashboards por rol de usuario

## 10. Auditoría

### 10.1 Registro de Acciones
- Registro completo de acciones realizadas en el sistema
- Fecha, hora y usuario responsable de cada acción
- Registro de modificaciones en datos importantes

### 10.2 Filtros y Exportación
- Filtros avanzados para búsqueda de registros de auditoría
- Exportación de registros en múltiples formatos (CSV, PDF)
- Búsqueda por fechas, usuarios o tipos de acciones

### 10.3 Cuentas de Auditor Externo
- Creación de cuentas de auditor externo con caducidad
- Acceso limitado a información específica de auditoría
- Seguimiento completo de actividades realizadas por auditores externos

## Requisitos No Funcionales

### 1. Seguridad
- Autenticación y autorización basada en roles
- Protección contra ataques comunes (CSRF, XSS)
- Encriptación de datos sensibles

### 2. Rendimiento
- Tiempo de respuesta menor a 3 segundos para operaciones principales
- Soporte para múltiples usuarios concurrentes
- Optimización de consultas a base de datos

### 3. Disponibilidad
- Sistema disponible el 99% del tiempo
- Backup automático de datos
- Procesos de recuperación ante desastres

### 4. Usabilidad
- Interfaz intuitiva y fácil de usar
- Navegación clara y consistente
- Soporte para múltiples idiomas (si aplica)

### 5. Mantenibilidad
- Código modular y bien documentado
- Facilidad para añadir nuevas funcionalidades
- Actualizaciones automáticas cuando sea posible

## Requisitos de Integración

### 1. Base de Datos
- Conexión con MariaDB como sistema de gestión de base de datos
- Esquema de base de datos definido en schema.sql
- Datos de muestra en data.sql

### 2. Despliegue
- Docker Compose para despliegue único (base de datos + aplicación)
- Imágenes publicadas en GitHub Container Registry
- Soporte para entornos de desarrollo y producción

### 3. Pruebas
- Pruebas unitarias con JUnit 6 y Mockito
- Pruebas funcionales con base de datos (ips_test)
- Cobertura de código con JaCoCo
- Reportes de pruebas en formato HTML