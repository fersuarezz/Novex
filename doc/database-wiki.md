# Base de Datos

## Visión General

El sistema utiliza MariaDB como base de datos para gestionar todos los datos del club deportivo. La estructura de la base de datos está diseñada para soportar todas las funcionalidades del sistema de gestión integral, incluyendo instalaciones, reservas, personal, cursos y mantenimiento.

## Esquema de Base de Datos

### Estructura General
El esquema de base de datos está organizado en tablas relacionadas que permiten gestionar eficientemente todos los aspectos del club deportivo:

#### Tablas Principales
1. **Usuarios**: Gestión de todos los usuarios del sistema (administradores, empleados, socios, instructores)
2. **Instalaciones**: Registro y gestión de todas las instalaciones del club
3. **Reservas**: Sistema completo de reservas de instalaciones
4. **Cursos**: Gestión de cursos y programas educativos
5. **Personal**: Información sobre empleados y equipos de trabajo
6. **Incidencias**: Registro y gestión de incidencias y mantenimiento
7. **Facturación**: Sistema completo de facturación y pagos
8. **Bonos**: Gestión de paquetes de usos y descuentos

### Diagramas de Base de Datos
El sistema incluye diagramas drawio que muestran la estructura completa:

#### Archivos de Diagrama
- `db-01.drawio`: Diagrama general del sistema
- `db-02.drawio`: Diagrama de usuarios y roles
- `db-03.drawio`: Diagrama de instalaciones y reservas
- `db-04.drawio`: Diagrama de personal y equipos
- `db-05.drawio`: Diagrama de cursos e inscripciones
- `db-06.drawio`: Diagrama de incidencias y mantenimiento
- `db-07.drawio`: Diagrama de facturación y pagos
- `db-08.drawio`: Diagrama de bonos y descuentos

## Tablas y Relaciones

### Tabla de Usuarios
```sql
CREATE TABLE usuarios (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    tipo_usuario ENUM('administrador', 'empleado', 'socio', 'instructor', 'auditor') NOT NULL,
    fecha_registro DATE NOT NULL,
    estado BOOLEAN DEFAULT TRUE,
    telefono VARCHAR(20),
    direccion TEXT
);
```

### Tabla de Instalaciones
```sql
CREATE TABLE instalaciones (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    tipo_instalacion VARCHAR(50) NOT NULL,
    capacidad INT DEFAULT 1,
    estado ENUM('abierto', 'cerrado', 'reservado', 'en_curso', 'en_mantenimiento') DEFAULT 'cerrado',
    horario_apertura TIME,
    horario_cierre TIME,
    ubicacion TEXT,
    activa BOOLEAN DEFAULT TRUE
);
```

### Tabla de Reservas
```sql
CREATE TABLE reservas (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    id_instalacion INT NOT NULL,
    fecha_reserva DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    tipo_reserva ENUM('individual', 'grupal') DEFAULT 'individual',
    estado ENUM('pendiente', 'confirmada', 'cancelada', 'realizada') DEFAULT 'pendiente',
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (id_usuario) REFERENCES usuarios(id),
    FOREIGN KEY (id_instalacion) REFERENCES instalaciones(id)
);
```

### Tabla de Cursos
```sql
CREATE TABLE cursos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    descripcion TEXT,
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    capacidad_maxima INT NOT NULL,
    id_instructor INT NOT NULL,
    estado ENUM('activo', 'inactivo', 'completado') DEFAULT 'activo',
    FOREIGN KEY (id_instructor) REFERENCES usuarios(id)
);
```

### Tabla de Personal
```sql
CREATE TABLE personal (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    id_equipo INT,
    fecha_contratacion DATE NOT NULL,
    tipo_contrato VARCHAR(50),
    salario DECIMAL(10,2),
    especialidad VARCHAR(100),
    disponibilidad JSON,
    estado BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (id_usuario) REFERENCES usuarios(id),
    FOREIGN KEY (id_equipo) REFERENCES equipos(id)
);
```

### Tabla de Incidencias
```sql
CREATE TABLE incidencias (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_instalacion INT NOT NULL,
    id_responsable INT,
    tipo_incidencia VARCHAR(100) NOT NULL,
    descripcion TEXT,
    prioridad ENUM('baja', 'media', 'alta', 'critica') DEFAULT 'media',
    estado ENUM('abierta', 'en_proceso', 'resuelta', 'cerrada') DEFAULT 'abierta',
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_resolucion DATETIME,
    archivo_adjunto VARCHAR(255),
    FOREIGN KEY (id_instalacion) REFERENCES instalaciones(id),
    FOREIGN KEY (id_responsable) REFERENCES usuarios(id)
);
```

### Tabla de Facturación
```sql
CREATE TABLE recibos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    id_curso INT,
    fecha_emision DATE NOT NULL,
    periodo_inicio DATE NOT NULL,
    periodo_fin DATE NOT NULL,
    importe_total DECIMAL(10,2) NOT NULL,
    estado ENUM('pendiente', 'pagado', 'rechazado', 'devuelto') DEFAULT 'pendiente',
    fecha_pago DATETIME,
    metodo_pago VARCHAR(50),
    numero_referencia VARCHAR(100),
    FOREIGN KEY (id_usuario) REFERENCES usuarios(id),
    FOREIGN KEY (id_curso) REFERENCES cursos(id)
);
```

### Tabla de Bonos
```sql
CREATE TABLE bonos (
    id INT AUTO_INCREMENT PRIMARY KEY,
    id_usuario INT NOT NULL,
    tipo_bono INT NOT NULL,
    cantidad_usos INT NOT NULL,
    fecha_compra DATE NOT NULL,
    estado ENUM('activo', 'usado', 'vencido') DEFAULT 'activo',
    fecha_vencimiento DATE,
    FOREIGN KEY (id_usuario) REFERENCES usuarios(id)
);
```

## Relaciones entre Tablas

### Relaciones Clave
1. **Usuarios - Reservas**: Un usuario puede hacer múltiples reservas
2. **Instalaciones - Reservas**: Una instalación puede tener múltiples reservas
3. **Cursos - Inscripciones**: Un curso tiene múltiples inscripciones
4. **Personal - Equipos**: El personal pertenece a equipos de trabajo
5. **Usuarios - Facturación**: Los usuarios generan recibos
6. **Instalaciones - Incidencias**: Las incidencias están asociadas a instalaciones

### Índices y Optimización
El esquema incluye índices para mejorar el rendimiento:

#### Índices Principales
- Índices en campos de búsqueda frecuentes (email, fecha, estado)
- Índices compuestos para consultas complejas
- Índices para relaciones entre tablas

## Configuración de Seguridad

### Usuarios de Base de Datos
El sistema utiliza usuarios específicos con permisos limitados:

#### Usuario Principal
- Nombre: `ips_user`
- Permisos: Lectura/escritura en tablas del sistema
- Acceso restringido a datos sensibles

#### Usuario de Backup
- Nombre: `backup_user`
- Permisos: Solo lectura para copias de seguridad
- Acceso limitado a bases de datos

### Protección de Datos
- Encriptación de contraseñas con hash seguro
- Separación de datos sensibles
- Registro completo de accesos y modificaciones
- Cumplimiento con normativas de protección de datos

## Scripts de Inicialización

### Archivo schema.sql
El archivo `schema.sql` contiene todas las definiciones de tablas y relaciones:

#### Estructura del Archivo
1. Eliminación de tablas existentes (si las hay)
2. Creación de todas las tablas con sus estructuras
3. Definición de claves primarias y foráneas
4. Creación de índices para optimización
5. Definición de restricciones de datos

### Archivo data.sql
El archivo `data.sql` contiene datos iniciales:

#### Datos Iniciales
- Usuarios de prueba (administrador, empleados, socios)
- Tipos de instalaciones comunes
- Configuración inicial del sistema
- Datos de ejemplo para pruebas

## Optimización y Rendimiento

### Consultas Optimizadas
El sistema incluye consultas optimizadas para las funcionalidades principales:

#### Consultas Comunes
- Búsqueda de instalaciones disponibles
- Verificación de disponibilidad de reservas
- Cálculo de descuentos por uso frecuente
- Generación de reportes de uso

### Gestión de Memoria
- Configuración adecuada de buffers de memoria
- Optimización de consultas complejas
- Uso eficiente de índices
- Gestión de conexiones concurrentes

## Integración con el Sistema

### Acceso desde la Aplicación
La aplicación Spring Boot se conecta a la base de datos mediante:

#### Configuración JDBC
- Cadena de conexión específica para MariaDB
- Pool de conexiones para mejor rendimiento
- Manejo de transacciones
- Gestión de errores y excepciones

### Mapeo Objeto-Relacional
El sistema utiliza Spring JDBC para el mapeo entre objetos Java y registros de base de datos:

#### Repositorios
- Repositorios específicos para cada entidad
- Métodos para consultas comunes
- Implementación de transacciones
- Manejo de errores de acceso a datos

## Mejoras Continuas

### Actualizaciones del Esquema
El sistema permite actualizaciones del esquema:

#### Procedimiento de Actualización
1. Creación de scripts de migración
2. Verificación de compatibilidad
3. Aplicación de cambios en entornos de prueba
4. Implementación en producción

### Optimización Continua
- Análisis continuo de rendimiento
- Revisión de consultas y índices
- Actualización de configuraciones de base de datos
- Mejoras basadas en uso real del sistema

## Documentación de Diagramas

### Diagrama Entidad-Relación
Los diagramas drawio proporcionan una visión clara:

#### Elementos Incluidos
- Entidades principales y sus atributos
- Relaciones entre entidades
- Cardinalidades de las relaciones
- Tipos de datos y restricciones

#### Uso en el Desarrollo
- Guía para desarrollo de funcionalidades
- Referencia para mantenimiento del sistema
- Documentación para nuevos desarrolladores