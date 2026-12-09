# Gestión de Versiones

## Visión General

Este documento describe el sistema de gestión de versiones del proyecto "Sistema de Gestión Integral de Clubes Deportivos" (IPS2026-PL41). Incluye información sobre las imágenes Docker, etiquetas, procesos de integración continua y prácticas recomendadas para el control de versiones.

## Imágenes Docker

### Estructura de Etiquetas

El sistema utiliza un esquema de etiquetas de imagen Docker para identificar diferentes versiones:

#### Etiquetas Disponibles
1. **dev**: Versión de desarrollo más reciente
2. **dev-<sha>**: Versión específica basada en commit (donde <sha> es el hash del commit)
3. **stable**: Versión estable más reciente
4. **vX.Y.Z**: Versiones específicas numeradas

### Procesos de Construcción

#### Construcción Automática
1. **Desarrollo**: Imágenes construidas en cada push a la rama develop
2. **Estable**: Imágenes construidas y etiquetadas cuando se fusiona a la rama main
3. **Versiones Específicas**: Imágenes construidas para cada versión etiquetada

### Publicación Automática

#### Proceso de Publicación
1. Al hacer push a la rama main, se construye y publica la imagen estable
2. Para cada tag git, se publica una versión específica
3. Imágenes se publican en GitHub Container Registry
4. Se mantienen registros completos de todas las versiones publicadas

## Versionado Semántico

### Sistema de Versionado
El proyecto sigue el versionado semántico (SemVer):

#### Formato de Versiones
- **v1.0.0**: Versión inicial estable
- **v1.1.0**: Nuevas funcionalidades compatibles
- **v1.1.1**: Correcciones de errores menores
- **v2.0.0**: Cambios incompatibles

### Etiquetas de Versiones
#### Creación de Etiquetas
```bash
# Crear etiqueta para versión específica
git tag -a v1.2.3 -m "Versión 1.2.3 con nuevas funcionalidades"

# Publicar etiqueta
git push origin v1.2.3
```

#### Versiones Estables
- Se publican imágenes con etiquetas `stable`
- Imágenes etiquetadas con el número de versión más reciente
- Se mantiene compatibilidad entre versiones estables

## Procesos de Integración Continua

### GitHub Actions Workflows

#### Workflow de Desarrollo
```yaml
name: Desarrollo
on:
  push:
    branches: [ develop ]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      - name: Set up JDK
        uses: actions/setup-java@v2
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Build with Maven
        run: mvn clean package
      - name: Build Docker Image
        run: docker build -t ${{ secrets.DOCKER_USERNAME }}/ips-dev:${{ github.sha }} .
      - name: Push to Registry
        run: |
          docker login -u ${{ secrets.DOCKER_USERNAME }} -p ${{ secrets.DOCKER_PASSWORD }}
          docker push ${{ secrets.DOCKER_USERNAME }}/ips-dev:${{ github.sha }}
```

#### Workflow de Estable
```yaml
name: Versión Estable
on:
  push:
    branches: [ main ]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      - name: Set up JDK
        uses: actions/setup-java@v2
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Build with Maven
        run: mvn clean package
      - name: Build Docker Image
        run: |
          docker build -t ${{ secrets.DOCKER_USERNAME }}/ips-stable .
          docker tag ${{ secrets.DOCKER_USERNAME }}/ips-stable ${{ secrets.DOCKER_USERNAME }}/ips-stable:${{ github.ref_name }}
      - name: Push to Registry
        run: |
          docker login -u ${{ secrets.DOCKER_USERNAME }} -p ${{ secrets.DOCKER_PASSWORD }}
          docker push ${{ secrets.DOCKER_USERNAME }}/ips-stable
          docker push ${{ secrets.DOCKER_USERNAME }}/ips-stable:${{ github.ref_name }}
```

### Pruebas Automatizadas

#### Proceso de Pruebas
1. **Pruebas Unitarias**: Ejecutadas en cada push/pull request
2. **Pruebas Funcionales**: Verificación de funcionalidades completas
3. **Cobertura de Código**: Medición con JaCoCo
4. **Reportes Automáticos**: Generación de informes de calidad

#### Verificación de Calidad
- Métricas de cobertura mínima requerida (80%)
- Análisis estático del código
- Pruebas de rendimiento
- Validación de seguridad

## Gestión de Ramas

### Estructura de Ramas
#### Ramas Principales
1. **main**: Rama estable con versiones estables
2. **develop**: Rama de desarrollo con características en desarrollo
3. **release/**: Ramas para preparar lanzamientos
4. **hotfix/**: Ramas para correcciones urgentes

#### Procedimiento de Desarrollo
1. Crear rama desde develop para nuevas funcionalidades
2. Realizar commits en la rama de funcionalidad
3. Crear pull request a develop
4. Integrar funcionalidades en develop tras revisión
5. Fusionar develop a main para versión estable

### Ciclo de Vida de Versiones

#### Desarrollo
- Funcionalidades nuevas en rama develop
- Pruebas continuas
- Integración continua

#### Preparación de Lanzamiento
- Crear rama release desde main
- Correcciones de última hora
- Pruebas exhaustivas
- Actualización de documentación

#### Lanzamiento
- Fusionar release a main
- Crear tag de versión
- Publicar imagen estable
- Documentar cambios

## Historial de Versiones

### Versiones Anteriores

#### v1.0.0 - Versión Inicial
- Implementación básica del sistema
- Funcionalidades principales: reservas, instalaciones, personal
- Sistema de base de datos completo
- Interfaz web básica

#### v1.1.0 - Mejoras de Funcionalidad
- Sistema de bonos y descuentos
- Mejoras en el dashboard
- Integración con sistema de pagos SEPA
- Optimización de rendimiento

#### v1.2.0 - Extensión de Capabilities
- Sistema de alquileres empresariales
- Mejoras en el módulo de auditoría
- Configuración avanzada de bonos
- Documentación completa del sistema

### Versiones en Desarrollo

#### v1.3.0 - Futuras Mejoras
- Integración con sistemas de notificación avanzados
- Funcionalidades de reporte mejoradas
- Optimización de base de datos
- Mejoras en experiencia de usuario

## Recomendaciones para Usuarios

### Selección de Imagen
#### Para Desarrollo
```bash
# Usar imagen de desarrollo
docker pull ghcr.io/usuario/ips-dev:latest
```

#### Para Producción
```bash
# Usar imagen estable
docker pull ghcr.io/usuario/ips-stable:v1.2.0
```

### Actualización de Sistemas
#### Procedimiento de Actualización
1. Verificar compatibilidad con versión actual
2. Realizar backup de datos antes de actualizar
3. Seguir el proceso de despliegue recomendado
4. Verificar funcionamiento después de la actualización

## Mejoras Continuas

### Actualizaciones Automáticas
#### Procedimiento de Actualización
1. Sistema detecta nuevas versiones disponibles
2. Notificaciones automáticas a usuarios
3. Procesos de actualización automatizados
4. Verificación de compatibilidad

### Optimización de Imágenes
#### Mejoras Realizadas
- Reducción del tamaño de imágenes Docker
- Optimización de uso de recursos
- Mejora en tiempos de arranque
- Implementación de capas eficientes

## Seguridad y Mantenimiento

### Procedimientos de Seguridad
#### Verificación de Imágenes
1. Escaneo de vulnerabilidades en imágenes
2. Validación de integridad de imágenes
3. Actualización automática de dependencias
4. Registro completo de procesos de seguridad

### Backup y Recuperación
#### Procedimiento de Backup
1. Copias automáticas de imágenes estables
2. Archivo de backup con fecha y hora
3. Verificación de integridad del backup
4. Documentación completa del proceso

## Conclusión

El sistema de gestión de versiones proporciona:

- **Flexibilidad**: Diversidad de etiquetas para diferentes entornos
- **Automatización**: Procesos CI/CD completos
- **Seguridad**: Verificaciones y escaneos automáticos
- **Documentación**: Historial completo de cambios
- **Actualizaciones**: Procedimientos claros para mantenimiento

Este enfoque garantiza una gestión eficiente del ciclo de vida del software mientras proporciona flexibilidad para diferentes necesidades de desarrollo y producción.