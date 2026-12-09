# Despliegue y Configuración

## Visión General

El módulo de despliegue y configuración permite instalar y ejecutar el sistema de gestión integral de clubes deportivos utilizando tecnologías modernas como Docker y Docker Compose. Incluye la configuración necesaria para entornos de desarrollo y producción.

## Docker Compose para Despliegue Único

### Estructura del Despliegue
El sistema utiliza Docker Compose para crear un entorno completo con:

#### Componentes Incluidos
- **Base de datos MariaDB**: Almacén de datos del sistema
- **Aplicación Spring Boot**: Servidor web principal
- **Red compartida**: Conexión entre contenedores

### Archivo docker-compose.yml
```yaml
version: '3.8'
services:
  database:
    image: mariadb:10.5
    container_name: ips_database
    environment:
      MYSQL_ROOT_PASSWORD: rootpassword
      MYSQL_DATABASE: ips_db
      MYSQL_USER: ips_user
      MYSQL_PASSWORD: ips_password
    volumes:
      - db_data:/var/lib/mysql
      - ./src/main/resources/db/schema.sql:/docker-entrypoint-initdb.d/schema.sql
      - ./src/main/resources/db/data.sql:/docker-entrypoint-initdb.d/data.sql
    ports:
      - "3306:3306"
    networks:
      - ips_network

  app:
    image: ${IMAGE_NAME}:${IMAGE_TAG}
    container_name: ips_application
    depends_on:
      - database
    environment:
      DB_HOST: database
      DB_PORT: 3306
      DB_NAME: ips_db
      DB_USER: ips_user
      DB_PASSWORD: ips_password
    ports:
      - "8080:8080"
    networks:
      - ips_network

volumes:
  db_data:

networks:
  ips_network:
    driver: bridge
```

## Imágenes Docker

### Creación de Imágenes
El sistema utiliza imágenes Docker para el despliegue:

#### Etiquetas de Imagen
- **dev**: Versión de desarrollo
- **dev-<sha>**: Versión específica basada en commit
- **stable**: Versión estable
- **versiones específicas**: Versiones numeradas

### Proceso de Construcción
1. Compilación del proyecto con Maven
2. Generación del archivo WAR o JAR
3. Creación de imagen Docker con la aplicación
4. Etiquetado y publicación en GitHub Container Registry

### Publicación Automática
- Sistema que publica automáticamente imágenes nuevas
- Verificación automática de calidad antes de publicación
- Registro completo de versiones publicadas

## Configuración de Entornos

### Entorno de Desarrollo
#### Requisitos
- Java 17
- Maven
- Docker y Docker Compose
- IDE compatible

#### Configuración
- Variables de entorno específicas para desarrollo
- Base de datos local de prueba
- Acceso a herramientas de depuración
- Configuraciones de logging específicas

### Entorno de Producción
#### Requisitos
- Servidor Linux con Docker
- Configuración de red segura
- Backup automatizado
- Monitoreo de sistema

#### Configuración
- Variables de entorno para producción
- Base de datos remota
- Configuraciones de seguridad avanzadas
- Integración con sistemas de monitoreo

## Instalación del Sistema

### Requisitos Previos
#### Software Necesario
- Docker Engine (versión 20.10 o superior)
- Docker Compose (versión 1.28 o superior)
- Java 17
- Maven 3.6 o superior

#### Hardware Requerido
- CPU: Mínimo 2 núcleos
- Memoria RAM: Mínimo 4 GB
- Espacio de almacenamiento: Mínimo 10 GB disponible

### Paso a Paso de Instalación
#### 1. Clonar el Repositorio
```bash
git clone https://github.com/usuario/IPS2026-PL41.git
cd IPS2026-PL41
```

#### 2. Configurar Variables de Entorno
```bash
cp .env.example .env
# Editar .env con los valores adecuados
```

#### 3. Construir Imágenes Docker
```bash
docker-compose build
```

#### 4. Iniciar el Sistema
```bash
docker-compose up -d
```

#### 5. Verificar el Despliegue
```bash
docker-compose ps
# Verificar que ambos contenedores estén en estado "Up"
```

## Configuración de Base de Datos

### Esquema de Base de Datos
El esquema está definido en `schema.sql` y contiene:

#### Tablas Principales
- Usuarios y roles
- Instalaciones y tipos de instalación
- Reservas y disponibilidad
- Cursos e inscripciones
- Personal y equipos
- Incidencias y mantenimiento
- Facturación y pagos

### Datos de Muestra
El archivo `data.sql` contiene datos de muestra para facilitar la prueba:

#### Usuarios de Prueba
- Administrador: administrador@admin.com (password123)
- Empleados, socios y instructores específicos

#### Datos de Instalación
- Tipos de instalaciones comunes
- Horarios de apertura y cierre
- Configuraciones iniciales

## Actualización del Sistema

### Proceso de Actualización
#### 1. Obtener la Última Versión
```bash
git pull origin main
```

#### 2. Reconstruir Imágenes (si es necesario)
```bash
docker-compose build
```

#### 3. Reiniciar el Sistema
```bash
docker-compose down
docker-compose up -d
```

### Versionado de Imágenes
El sistema sigue un esquema de versionado:

#### Etiquetas Disponibles
- `latest`: Última versión estable
- `v1.0.0`, `v1.1.0`, etc.: Versiones específicas
- `dev`: Versión de desarrollo más reciente

### Backup y Recuperación
#### Procedimiento de Backup
- Copia de seguridad automática de la base de datos
- Archivo de backup con fecha y hora
- Verificación de integridad del backup

#### Recuperación de Datos
- Proceso de restauración desde backup
- Verificación de consistencia de datos
- Documentación completa del proceso

## Seguridad en el Despliegue

### Configuración de Red
- Red privada entre contenedores
- Acceso controlado a puertos
- Firewall configurado para protección

### Autenticación y Autorización
- Configuración de usuarios en base de datos
- Gestión de credenciales seguras
- Sistema de permisos por roles

### Protección de Datos
- Encriptación de datos sensibles
- Protección de información personal
- Cumplimiento con normativas de protección de datos

## Monitoreo y Mantenimiento

### Sistema de Logging
El sistema incluye:

#### Niveles de Log
- INFO: Información general del sistema
- DEBUG: Detalles técnicos para depuración
- WARN: Advertencias importantes
- ERROR: Errores críticos

#### Registro de Logs
- Archivos de log en contenedores
- Sistema centralizado de logs si es necesario
- Rotación automática de archivos de log

### Monitoreo del Sistema
#### Métricas de Monitorización
- Uso de CPU y memoria
- Estado de la base de datos
- Conectividad entre componentes
- Tiempo de respuesta del sistema

#### Herramientas de Monitorización
- Sistema de alertas automáticas
- Dashboards interactivos
- Reportes periódicos de estado

## Solución de Problemas Comunes

### Problemas de Conexión
#### Verificación de Conexión a Base de Datos
```bash
docker-compose ps
# Verificar que ambos contenedores estén corriendo
docker logs ips_database
# Revisar errores en la base de datos
```

#### Configuración de Redes
- Verificar que las redes estén correctamente configuradas
- Comprobar puertos disponibles
- Validar conectividad entre contenedores

### Problemas de Despliegue
#### Reconstrucción del Sistema
```bash
docker-compose down
docker-compose build --no-cache
docker-compose up -d
```

#### Verificación de Imágenes
- Comprobar que las imágenes estén correctamente etiquetadas
- Validar que no haya conflictos de versiones
- Verificar integridad de archivos de configuración

## Documentación Adicional

### Archivos de Configuración
El sistema incluye archivos de configuración específicos:

#### application.properties
- Configuración general de la aplicación
- Parámetros de conexión a base de datos
- Configuraciones de seguridad

#### Dockerfile
- Instrucciones para construir la imagen
- Dependencias necesarias
- Configuración del entorno de ejecución

### Scripts de Automatización
El sistema incluye scripts útiles:

#### Scripts de Despliegue
- Scripts para despliegue automático
- Scripts para backup y restauración
- Scripts para actualizaciones

#### Scripts de Prueba
- Scripts para verificación de funcionamiento
- Scripts para validación de configuración
- Scripts para testeo de componentes

## Mejoras Continuas

### Actualización Automática
- Sistema que detecta automáticamente nuevas versiones
- Procesos de actualización automatizados
- Verificaciones de compatibilidad

### Optimización del Despliegue
- Mejoras en tiempos de arranque
- Optimización de uso de recursos
- Reducción de tamaño de imágenes Docker