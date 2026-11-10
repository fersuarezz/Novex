[![Build Status](https://github.com/fersuarezz/IPS2026-PL41/actions/workflows/test.yml/badge.svg)](https://github.com/fersuarezz/IPS2026-PL41/actions/workflows/test.yml)
[![Javadoc](https://img.shields.io/badge/%20-javadoc-blue)](https://fersuarezz.github.io/IPS2026-PL41/)

# IPS2026-PL41

Aplicación web desarrollada con **Spring Boot** (Spring MVC) y vistas **JSP**, que utiliza **MariaDB** como base de datos.
El proyecto se puede levantar completo (aplicación + base de datos) con **Docker** mediante un solo comando.

## Tecnologías

- **Java 17**
- **Spring Boot 4** con Spring MVC: controladores, inyección de dependencias y configuración
- **JSP + JSTL** para las vistas, servidas por el Tomcat embebido de Spring Boot
- **Spring JDBC** (`JdbcTemplate`) para el acceso a base de datos
- **MariaDB** como base de datos
- **SLF4J** (con Logback) para los logs
- **Lombok** para generar getters, setters y constructores
- **JUnit 6** y **Mockito** para las pruebas
- **Maven** para la compilación, pruebas y reports
- **Docker / Docker Compose** para el despliegue

## Arranque rápido con Docker (un solo comando)

Requisito: tener instalado [Docker](https://docs.docker.com/get-docker/) (Docker Desktop en Windows/Mac).
No es necesario tener instalado Java, Maven ni MariaDB.

Desde la carpeta raíz del proyecto:

```
docker compose up --build
```

Cuando en la consola aparezca `Started Application`, abrir **http://localhost:8080**

- La primera vez tarda unos minutos, ya que descarga las imágenes y compila el proyecto.
- Para parar la aplicación: `Ctrl+C` o `docker compose down`
- Para parar y borrar también los datos de la base de datos: `docker compose down -v`

Este comando levanta dos contenedores:
- `db`: MariaDB, que crea automáticamente la base de datos `ips` y el usuario `ips` (contraseña `ips`)
- `app`: la aplicación Spring Boot, que se compila con el `Dockerfile` y espera a que la base de datos esté lista antes de arrancar

En cada arranque se ejecutan `schema.sql` y `data.sql`, por lo que la base de datos se recrea con los datos iniciales si el valor de `spring.sql.init.mode` es `always` (por defecto). Para conservar los datos entre arranques, cambiarlo a `never` en `application.properties`.

Si los puertos 8080 o 3306 ya están ocupados en el equipo, se pueden cambiar en la sección `ports` de `docker-compose.yml`
(el puerto 3306 solo es necesario para conectarse a la base de datos desde fuera de Docker, por ejemplo con DBeaver o HeidiSQL).

## Estructura del proyecto

Arquitectura MVC organizada por capas en el paquete `giis.ips`:

- `giis.ips.Application`: punto de entrada de la aplicación
- `giis.ips.controller`: controladores web y de API (`@Controller` y `@RestController`) con el manejador global de errores. Trabajan con DTOs y servicios.
- `giis.ips.service`: lógica de negocio y validaciones (`@Service`). Define interfaces que necesita la capa de datos.
- `giis.ips.repository`: implementa las interfaces de acceso a datos de la capa de servicios (`@Repository`) con JDBC. Contiene las entidades.
- `giis.ips.domain`: lo que maneja la aplicación. `model` contiene los DTOs y enums, `exception` las excepciones de negocio. No depende de ninguna capa.
`giis.ips.security`: perfil activo en sesión e anotaciones de rol.
- `giis.ips.config`: configuración Spring

### Inversión de dependencias

El servicio necesita acceso a datos, pero no depende de cómo se implementan. La interfaz (`UserDao`) está en `service`, y `repository` la implementa. De esta forma, el repositorio depende del servicio, pero nunca al revés. Esto permite:
- Testear la capa de servicios con un mock del repositorio (Mockito)
- Cambiar la implementación del repositorio (por ejemplo, usar JPA en vez de JDBC) sin tocar la capa de servicios
- Las entidades son del paquete `repository`, por lo que no se exponen a la capa de servicios ni a los controladores. La capa de servicios trabaja con DTOs.

### Entidades y DTOs
Se ha separado entre:
- Entidades (`repository`): representan una fila en la base de datos. No salen del repositorio.
- DTOs (`model`): representan los datos que se envían a la vista o a la API.

### Estructura de capertas
Estructura de carpetas (estándar de Maven):

- `src/main/java`: código fuente de la aplicación
- `src/main/resources`: configuración (`application.properties`) y scripts de base de datos (`schema.sql`, `data.sql`)
- `src/main/webapp/WEB-INF/jsp`: vistas JSP (no accesibles directamente desde el navegador, solo a través de los controladores)
- `src/main/webapp/resources`: ficheros estáticos (estilos, imágenes, scripts)
- `src/test/java`: pruebas unitarias
- `src/test/resources`: configuración para las pruebas
- `Dockerfile` y `docker-compose.yml`: construcción y arranque con Docker
- `target`: generado con el código objeto, el war y los reports

Para añadir una pantalla nueva basta con crear un método en un controlador que devuelva el nombre de la vista
(por ejemplo `"ejemplos/lista"`) y la JSP correspondiente en `src/main/webapp/WEB-INF/jsp/ejemplos/lista.jsp`.

## Requisitos para el desarrollo

- Java 17 JDK
- Maven (o un IDE con soporte de Maven)
- Docker, para levantar la base de datos MariaDB (o bien una instalación local de MariaDB)

### Base de datos

La configuración de la conexión está en `src/main/resources/application.properties`
(`spring.datasource.url`, `spring.datasource.username`, `spring.datasource.password`).

La forma más sencilla de disponer de MariaDB durante el desarrollo es levantar solo el contenedor de la base de datos:

```
docker compose up db
```

Si se usa una instalación local de MariaDB, crear las bases de datos y el usuario:

```sql
CREATE DATABASE ips CHARACTER SET utf8mb4;
CREATE DATABASE ips_test CHARACTER SET utf8mb4;
CREATE USER 'ips'@'localhost' IDENTIFIED BY 'ips';
GRANT ALL ON ips.* TO 'ips'@'localhost';
GRANT ALL ON ips_test.* TO 'ips'@'localhost';
```

Las tablas se crean automáticamente al arrancar la aplicación a partir de `schema.sql` y se cargan los datos de `data.sql`.
Para conservar los datos entre arranques, cambiar `spring.sql.init.mode=always` por `never` en `application.properties`.

#### Herramientras de desarrollador de bases de datos
La aplicación arranca en el mapa de instalaciones (la raíz `/` redirige a `/map`); a `/dev-tools` se accede desde el menú lateral.
Se proporcionan en `/dev-tools` dos opciones para gestionar la base de datos desde un entorno gráfico:
- Inicializar base de datos: crea la estructura de la base de datos sin ningún dato inicial.
- Cargar datos de ejemplo: carga los datos de ejemplo en la base de datos.

## Ejecución del proyecto sin Docker

- Desde línea de comandos con [Apache Maven](https://maven.apache.org/download.cgi):
  - Asegurarse de que JAVA_HOME apunta a un JDK y no JRE
  - Arrancar la aplicación: `mvn spring-boot:run` y abrir http://localhost:8080
  - Solo pruebas unitarias: `mvn test`, todas las pruebas: `mvn verify`
  - Ejecución completa: `mvn install`, incluye generación del Javadoc
  - Generar el war sin ejecutar pruebas: `mvn package -DskipTests`; se puede ejecutar con `java -jar target/IPS2026-PL41-*.war`

- Desde Eclipse con M2Eclipse instalado (las distribuciones recientes ya lo incluyen):
  - Asegurarse de que está configurado un JDK: desde build path, editar JRE System Library y en Environment
    comprobar que JavaSE-17 apunta a un JDK en vez de un JRE
  - *Maven->Update Project*: actualiza todas las dependencias
  - *Run As->Maven install*: ejecuta este (u otros) comandos Maven desde Eclipse
  - Ejecutar la aplicación con *Run As->Java Application* sobre la clase `giis.ips.Application`
  - Ejecutar los tests en `src/test/java` con *Run As->JUnit Test*

## Pruebas

- Las pruebas de los servicios con Mockito no necesitan base de datos.
- Las pruebas con `@SpringBootTest` usan la base de datos `ips_test`,
  configurada en `src/test/resources/application.properties`, por lo que necesitan MariaDB en ejecución.
  Cada prueba parte de un estado conocido que se carga antes de ejecutarla.

## Reports

La ejecución con Maven compilará, ejecutará las pruebas y dispondrá de los reports en carpetas dentro de `target`:
- `reports/testapidocs/index.html`: javadoc del proyecto
- `reports/surefire.html`: report estándar de las pruebas unitarias (ut)
- `site/junit*`: report de todas las pruebas con el formato que genera junit
- `site/jacoco-ut`: reports de cobertura de código

## GitHub Actions y Dependabot

- `.github/workflows/test.yml`: en cada push o pull request hacia main compila la aplicación y ejecuta todas las pruebas.
  Levanta un contenedor de MariaDB con la base de datos `ips_test`, por lo que las pruebas que acceden a la base de datos
  también se ejecutan. Si se cambian el nombre, usuario o contraseña de la base de datos de pruebas,
  hay que cambiarlos tanto en este fichero como en `src/test/resources/application.properties`.
- `.github/workflows/pages.yml`: exporta el javadoc de la aplicación a GitHub Pages cuando se actualiza la rama main.
  La ejecución del workflow indicará fallo si no se ha configurado el repositorio para ello, por lo que se puede eliminar.
- `.github/dependabot.yml`: Dependabot crea una pull request cuando hay alguna dependencia que precisa actualización.
  Se recomienda mantenerlo y hacer merge de las pull requests que se creen.