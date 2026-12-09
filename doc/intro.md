# Introducción al Sistema de Gestión Integral de Clubes Deportivos

## Descripción General

El Sistema de Gestión Integral de Clubes Deportivos (IPS2026-PL41) es una aplicación web desarrollada para facilitar la gestión completa de clubes deportivos. El sistema permite gestionar instalaciones, reservas, bonos, cursos, personal, mantenimiento, cuotas mensuales y auditoría, todo en una única plataforma integral.

## Objetivos del Sistema

- **Gestión Integral**: Centralizar todas las operaciones del club deportivo en un solo sistema
- **Eficiencia Operativa**: Automatizar procesos repetitivos y mejorar la productividad
- **Optimización de Recursos**: Mejorar el uso de instalaciones y personal
- **Transparencia**: Proporcionar información clara sobre operaciones, pagos y disponibilidad
- **Seguridad**: Garantizar el control de acceso y registro completo de actividades

## Alcance del Sistema

El sistema cubre las siguientes áreas principales:

1. **Gestión de Instalaciones** - Mapa en tiempo real con estado actual
2. **Sistema de Reservas** - Reservas individuales o grupales con límites por tipo de instalación
3. **Gestión de Bonos** - Compra de paquetes de usos con descuentos
4. **Gestión de Cursos** - Creación, inscripción y gestión de cursos
5. **Gestión de Personal** - Empleados, equipos de trabajo y disponibilidad
6. **Mantenimiento e Incidencias** - Registro y asignación de incidencias
7. **Facturación y Cobros** - Generación de recibos y procesamiento SEPA
8. **Alquileres Empresariales** - Reservas para empresas externas
9. **Dashboard y Reportes** - KPIs y gráficas interactivas
10. **Auditoría** - Registro completo de acciones realizadas

## Tecnologías Utilizadas

El sistema está desarrollado utilizando las siguientes tecnologías:

- **Lenguaje**: Java 17
- **Framework Backend**: Spring Boot 4
- **Frontend**: JSP + JSTL
- **Acceso a Datos**: Spring JDBC
- **Base de Datos**: MariaDB
- **Despliegue**: Docker / Docker Compose

## Arquitectura del Sistema

El sistema sigue una arquitectura MVC (Modelo-Vista-Controlador) para una mejor organización y mantenimiento:

- **Controladores** (`giis.ips.controller`): Manejan las solicitudes HTTP y coordinan la lógica de negocio
- **Servicios** (`giis.ips.service`): Contienen la lógica de negocio del sistema
- **Repositorios** (`giis.ips.repository`): Acceden a los datos en la base de datos
- **Dominio** (`giis.ips.domain`): Representan las entidades del sistema
- **Seguridad** (`giis.ips.security`): Gestiona el control de acceso y autenticación
- **Configuración** (`giis.ips.config`): Configuración general del sistema

## Estructura del Proyecto

El proyecto está organizado en los siguientes directorios:

- `src/main/java`: Código fuente Java
- `src/main/resources`: Archivos de configuración y scripts SQL
- `src/main/webapp/WEB-INF/jsp`: Vistas JSP para la interfaz de usuario
- `src/test/java`: Pruebas unitarias y funcionales
- `docs`: Diagramas y planes de prueba
- `Dockerfile, docker-compose.yml`: Archivos de despliegue

## Beneficios del Sistema

1. **Reducción de Tiempo**: Automatización de procesos repetitivos
2. **Mejora de la Experiencia del Usuario**: Interfaz intuitiva y fácil de usar
3. **Control Total**: Acceso completo a información sobre todas las operaciones
4. **Flexibilidad**: Configuración flexible sin necesidad de recompilación
5. **Seguridad**: Registro completo de acciones y control de acceso