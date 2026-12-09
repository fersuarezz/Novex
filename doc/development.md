# Desarrollo y Herramientas

## Visión General

El módulo de desarrollo y herramientas proporciona la información necesaria para el entorno de desarrollo del sistema de gestión integral de clubes deportivos. Incluye las herramientas requeridas, configuración del entorno y usuarios de prueba para facilitar el desarrollo y pruebas.

## Entorno de Desarrollo

### Requisitos del Entorno
El sistema requiere un entorno de desarrollo con las siguientes características:

#### Software Necesario
- **Java 17**: Versión requerida para el desarrollo
- **Maven 3.6 o superior**: Gestor de dependencias y construcción
- **IDE compatible**: Recomendado IntelliJ IDEA, Eclipse o VS Code
- **Git**: Control de versiones
- **Docker y Docker Compose**: Para despliegue local

#### Hardware Requerido
- **CPU**: Mínimo 2 núcleos (recomendado 4)
- **Memoria RAM**: Mínimo 8 GB (recomendado 16 GB)
- **Espacio de almacenamiento**: Mínimo 20 GB disponible
- **Sistema Operativo**: Windows, Linux o macOS

### Configuración del Entorno
#### Instalación de Herramientas
```bash
# Instalación de Java 17
sudo apt update
sudo apt install openjdk-17-jdk

# Instalación de Maven
sudo apt install maven

# Instalación de Docker
curl -fsSL https://get.docker.com -o get-docker.sh
sh get-docker.sh
```

#### Configuración del Proyecto
```bash
# Clonar el repositorio
git clone https://github.com/usuario/IPS2026-PL41.git
cd IPS2026-PL41

# Configurar variables de entorno
cp .env.example .env
# Editar .env con valores adecuados

# Compilar el proyecto
mvn clean install
```

## Herramientas de Desarrollo

### IDE y Plugins Recomendados
#### IntelliJ IDEA
- Plugin Spring Boot
- Plugin Maven
- Plugin Database Tools
- Plugin Lombok (si se utiliza)

#### Eclipse
- Plugin Spring Tools 4
- Plugin m2eclipse
- Plugin JPA Tools
- Plugin Database Development

#### VS Code
- Plugin Java Extension Pack
- Plugin Spring Boot Extension Pack
- Plugin Maven Extension
- Plugin MySQL Extension

### Herramientas de Base de Datos
#### Administración de Base de Datos
- **DBeaver**: Cliente de base de datos gráfico
- **MySQL Workbench**: Para diseño y gestión de bases de datos
- **phpMyAdmin**: Interfaz web para gestión de MariaDB

#### Herramientas de Desarrollo
- **Postman**: Pruebas de APIs REST
- **JUnit 6**: Framework de pruebas unitarias
- **Mockito**: Framework de mocking para pruebas
- **JaCoCo**: Cobertura de código

### Herramientas de Desarrollo Web
#### Frontend
- **JSP + JSTL**: Tecnologías web del sistema
- **HTML/CSS/JavaScript**: Interfaz de usuario
- **Bootstrap**: Framework de diseño responsive

#### Backend
- **Spring Boot 4**: Framework principal
- **Spring JDBC**: Acceso a base de datos
- **Tomcat**: Servidor web embebido
- **Thymeleaf**: Otra opción para plantillas

## Usuarios de Prueba

### Cuentas Preconfiguradas
El sistema incluye usuarios de prueba para facilitar el desarrollo y pruebas:

#### Cuenta Administrador
- **Email**: administrador@admin.com
- **Contraseña**: password123
- **Rol**: administrador
- **Permisos**: Acceso completo al sistema

#### Cuentas Específicas por Rol
##### Empleados
- **Email**: empleado@club.com
- **Contraseña**: password123
- **Rol**: empleado
- **Permisos**: Gestión de instalaciones, personal y mantenimiento

##### Socios
- **Email**: socio@club.com
- **Contraseña**: password123
- **Rol**: socio
- **Permisos**: Reservas, cursos, gestión de bonos

##### Instructores
- **Email**: instructor@club.com
- **Contraseña**: password123
- **Rol**: instructor
- **Permisos**: Gestión de cursos, inscripciones, evaluación

### Configuración de Modo de Inicio de Sesión
El sistema permite configurar el modo de inicio de sesión:

#### Modos Disponibles
- **DROPDOWN**: Menú desplegable para selección de rol
- **LOGIN**: Formulario de login con contraseña
- **AUTO**: Inicio automático basado en IP o contexto

#### Configuración
```properties
# En application.properties
login.mode=DROPDOWN
# O
login.mode=LOGIN
```

## Scripts de Desarrollo

### Scripts Útiles para Desarrolladores
#### Scripts de Compilación
```bash
# Compilación completa del proyecto
mvn clean compile

# Ejecución de pruebas unitarias
mvn test

# Generación de reportes de cobertura
mvn jacoco:report

# Empaquetado para despliegue
mvn package
```

#### Scripts de Despliegue Local
```bash
# Iniciar el sistema con Docker Compose
docker-compose up -d

# Detener el sistema
docker-compose down

# Reconstruir e iniciar
docker-compose build && docker-compose up -d
```

### Scripts de Prueba
#### Ejecución de Pruebas Específicas
```bash
# Ejecutar solo pruebas de un paquete
mvn test -Dtest=ReservaServiceTest

# Ejecutar pruebas con cobertura
mvn clean test jacoco:report

# Ejecutar pruebas con filtro de grupo
mvn test -Dgroups="regression"
```

## Documentación Técnica Adicional

### Directorios del Proyecto
#### Estructura del Directorio
- **src/main/java**: Código fuente Java
- **src/main/resources**: Archivos de configuración y recursos
- **src/main/webapp/WEB-INF/jsp**: Vistas JSP
- **src/test/java**: Pruebas unitarias y funcionales
- **docs**: Documentación técnica y diagramas
- **Dockerfile, docker-compose.yml**: Archivos de despliegue

### Configuraciones Especiales
#### Archivo application.properties
```properties
# Base de datos
spring.datasource.url=jdbc:mariadb://localhost:3306/ips_db
spring.datasource.username=ips_user
spring.datasource.password=ips_password

# Logging
logging.level.giis.ips=DEBUG
logging.file.name=logs/application.log

# Seguridad
security.jwt.secret=secret-key
security.jwt.expiration=86400
```

#### Archivo logback-spring.xml
```xml
<configuration>
    <appender name="STDOUT" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>
    
    <root level="INFO">
        <appender-ref ref="STDOUT" />
    </root>
</configuration>
```

## Herramientas de Desarrollo Específicas

### Gestión de Dependencias
#### Maven POM
El archivo `pom.xml` contiene todas las dependencias necesarias:

```xml
<dependencies>
    <!-- Spring Boot -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    
    <!-- Spring JDBC -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-jdbc</artifactId>
    </dependency>
    
    <!-- MariaDB Driver -->
    <dependency>
        <groupId>org.mariadb.jdbc</groupId>
        <artifactId>mariadb-java-client</artifactId>
    </dependency>
    
    <!-- JSP Support -->
    <dependency>
        <groupId>org.apache.tomcat.embed</groupId>
        <artifactId>tomcat-embed-jasper</artifactId>
    </dependency>
    
    <!-- Test Dependencies -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

### Herramientas de Desarrollo del Equipo
#### Comunicación y Colaboración
- **GitHub**: Control de versiones y colaboración
- **Slack/Discord**: Comunicación en equipo
- **Confluence**: Documentación compartida
- **Jira**: Gestión de tareas y seguimiento

#### Herramientas de Desarrollo Ágil
- **GitFlow**: Flujo de trabajo Git
- **SonarQube**: Análisis de calidad del código
- **Jenkins**: Integración continua
- **DockerHub**: Registro de imágenes Docker

## Configuración de Entornos Específicos

### Entorno de Desarrollo Local
#### Requisitos Especiales
- Base de datos MariaDB local
- Servidor Tomcat embebido
- Configuración de logging específico
- Acceso a herramientas de desarrollo

### Entorno de Pruebas
#### Configuración Especial
- Base de datos de prueba separada
- Usuarios de prueba específicos
- Scripts de inicialización de datos
- Configuración de cobertura de código

## Mejoras Continuas

### Actualizaciones de Herramientas
El entorno se mantiene actualizado con las últimas herramientas:

#### Procedimiento de Actualización
1. Evaluación de nuevas versiones
2. Pruebas en entorno de desarrollo
3. Actualización controlada
4. Documentación de cambios

### Optimización del Entorno
#### Mejoras Realizadas
- Optimización de tiempos de compilación
- Reducción de uso de recursos
- Mejora de experiencia de desarrollador
- Integración de nuevas herramientas

## Recursos Adicionales

### Documentación del Proyecto
#### Archivos Específicos
- **README.md**: Descripción general del proyecto
- **docs/systemrequirements.md**: Requisitos del sistema
- **docs/architecture.md**: Arquitectura del sistema
- **docs/database-design.md**: Diseño de base de datos

### Documentación de API
#### Documentación Disponible
- **Swagger/OpenAPI**: Documentación automática de APIs
- **Postman Collections**: Colecciones de pruebas API
- **Ejemplos de Uso**: Códigos de ejemplo para desarrolladores

### Tutoriales y Guías
#### Recursos Disponibles
- **Guía de Desarrollo Rápido**: Inicio rápido para nuevos desarrolladores
- **Tutorial de Instalación**: Paso a paso para configurar el entorno
- **Guía de Pruebas**: Cómo escribir y ejecutar pruebas
- **Guía de Deploy**: Procedimiento de despliegue en diferentes entornos