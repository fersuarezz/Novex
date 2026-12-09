# Arquitectura del Sistema

## Visión General de la Arquitectura MVC

El sistema sigue una arquitectura Modelo-Vista-Controlador (MVC) que permite una separación clara de responsabilidades y facilita el mantenimiento y expansión del sistema.

### Controladores (giis.ips.controller)

Los controladores son los puntos de entrada del sistema que reciben las solicitudes HTTP y coordinan la interacción entre la vista y el modelo. Se encuentran en el paquete `giis.ips.controller` y se encargan de:

- Procesar las solicitudes del usuario
- Validar los datos recibidos
- Llamar a los servicios correspondientes
- Preparar los datos para la vista
- Redirigir a las páginas adecuadas

### Servicios (giis.ips.service)

Los servicios contienen la lógica de negocio del sistema y se encuentran en el paquete `giis.ips.service`. Su función principal es:

- Implementar la lógica de negocio
- Coordinar las operaciones entre diferentes componentes
- Validar los datos antes de ser procesados
- Gestionar transacciones de base de datos

### Repositorios (giis.ips.repository)

Los repositorios son responsables del acceso a los datos y se encuentran en el paquete `giis.ips.repository`. Proporcionan:

- Métodos para consultar, insertar, actualizar y eliminar datos
- Interfaz con la base de datos MariaDB
- Mapeo entre objetos Java y registros de base de datos

### Dominio (giis.ips.domain)

El paquete `giis.ips.domain` contiene las clases que representan las entidades del sistema:

- Clases que modelan los conceptos del negocio (Instalaciones, Usuarios, Reservas, etc.)
- Métodos de validación de datos
- Propiedades y relaciones entre entidades

### Seguridad (giis.ips.security)

El paquete `giis.ips.security` gestiona el control de acceso al sistema:

- Autenticación de usuarios
- Autorización de acciones según roles
- Gestión de sesiones
- Protección contra ataques comunes

### Configuración (giis.ips.config)

El paquete `giis.ips.config` contiene la configuración del sistema:

- Configuración de base de datos
- Configuración de seguridad
- Configuración de vistas (JSP)
- Configuración de servicios y beans de Spring

## Componentes Principales del Sistema

### 1. Módulo de Gestión de Instalaciones

Permite visualizar el mapa del club con el estado actual de cada instalación:
- Estado en tiempo real (abierto, cerrado, reservado, en curso, en mantenimiento)
- Filtros por tipo de instalación, estado y reservas del usuario

### 2. Módulo de Reservas

Sistema completo para gestionar reservas:
- Reservas individuales o grupales
- Límites de reserva por tipo de instalación (máximo 2 horas por tipo de instalación en 24 horas)
- Cancelaciones con devolución de bonos

### 3. Módulo de Gestión de Bonos

Gestión flexible de paquetes de usos:
- Compra de paquetes de usos (5, 10 o 20)
- Descuentos por cantidad y por características personales
- Sistema de descuentos acumulables

### 4. Módulo de Gestión de Cursos

Sistema completo para cursos y entrenamiento:
- Creación de cursos con horario, capacidad e instructor
- Sistema de inscripción con lista de espera
- Cancelaciones automáticas cuando hay solapamiento con cursos

### 5. Módulo de Gestión de Personal

Gestión completa del personal del club:
- Empleados, equipos de trabajo y jornadas laborales
- Disponibilidad por instalación y equipo
- Solicitudes de permisos y vacaciones
- Cobertura de instalaciones durante los horarios de apertura

### 6. Módulo de Mantenimiento e Incidencias

Registro y gestión de incidencias:
- Registro y asignación automática de incidencias
- Gestión de órdenes de reparación
- Medición de agua en piscinas con alertas automáticas

### 7. Módulo de Facturación y Cobros

Sistema completo para facturación:
- Generación de recibos mensuales para cursos
- Procesamiento de pagos SEPA direct-debit
- Gestión de devoluciones de recibos
- Reclamaciones de recibos devueltos

### 8. Módulo de Alquileres Empresariales

Gestión de alquileres para empresas externas:
- Reservas de instalaciones por empresas externas
- Gestión de fianzas y compensaciones
- Cálculo de costes con indemnizaciones

### 9. Módulo de Dashboard y Reportes

Visualización de KPIs y estadísticas:
- KPIs y gráficas interactivas
- Comparación de datos en diferentes periodos
- Resúmenes económicos, de incidencias, uso de instalaciones y reparaciones

### 10. Módulo de Auditoría

Registro completo de actividades:
- Registro completo de acciones realizadas en el sistema
- Filtros y exportación de registros de auditoría
- Cuentas de auditor externo con caducidad

## Integración y Comunicación

Los diferentes módulos del sistema se comunican entre sí a través de:

1. **Llamadas a servicios**: Los controladores invocan los métodos de los servicios correspondientes
2. **Acceso a datos**: Los servicios utilizan repositorios para acceder a la base de datos
3. **Mapeo objeto-relacional**: El sistema mapea objetos Java a registros de base de datos y viceversa
4. **Interfaz de usuario**: Las vistas JSP presentan la información al usuario final

## Seguridad del Sistema

El sistema implementa múltiples capas de seguridad:

- Autenticación mediante correo electrónico y contraseña
- Autorización basada en roles (administrador, empleado, socio, auditor)
- Protección contra ataques CSRF y XSS
- Validación de datos de entrada
- Registro completo de actividades para auditoría

## Escalabilidad

La arquitectura MVC permite una fácil escalabilidad del sistema:

- Componentes desacoplados que pueden evolucionar independientemente
- Modularidad que facilita la adición de nuevas funcionalidades
- Separación clara de responsabilidades que mejora el mantenimiento