# Configuración de Bonos

## Visión General

Este documento describe la configuración del sistema de bonos del club deportivo. El sistema permite la compra de paquetes de usos con descuentos por volumen y características personales, todo configurado mediante el archivo `passes.yml` sin necesidad de recompilación.

## Archivo passes.yml

### Estructura del Archivo

El archivo `passes.yml` contiene la configuración de los tipos y precios de bonos disponibles:

```yaml
passes:
  - id: 5
    name: Paquete de 5 usos
    price: 25.00
    discount: 0
    description: Paquete básico para usuarios ocasionales
  - id: 10
    name: Paquete de 10 usos
    price: 45.00
    discount: 0.10
    description: Descuento del 10% por volumen
  - id: 20
    name: Paquete de 20 usos
    price: 80.00
    discount: 0.15
    description: Descuento del 15% por volumen
```

### Campos de Configuración

#### id
- **Tipo**: Entero
- **Descripción**: Identificador único del paquete de bonos
- **Valores válidos**: 5, 10, 20

#### name
- **Tipo**: Cadena de texto
- **Descripción**: Nombre descriptivo del paquete
- **Ejemplo**: "Paquete de 5 usos"

#### price
- **Tipo**: Número decimal
- **Descripción**: Precio base del paquete en euros
- **Formato**: xx.xx

#### discount
- **Tipo**: Número decimal entre 0 y 1
- **Descripción**: Descuento por volumen aplicado al precio base
- **Formato**: 0.10 para 10% de descuento

#### description
- **Tipo**: Cadena de texto
- **Descripción**: Descripción detallada del paquete
- **Propósito**: Información adicional para usuarios

## Sistema de Descuentos

### Descuentos por Volumen

El sistema implementa un sistema progresivo de descuentos:

#### Paquete de 5 Usos
- Precio base: 25.00 €
- Descuento: Ninguno (0%)
- Precio final: 25.00 €

#### Paquete de 10 Usos
- Precio base: 45.00 €
- Descuento: 10%
- Precio final: 40.50 €

#### Paquete de 20 Usos
- Precio base: 80.00 €
- Descuento: 15%
- Precio final: 68.00 €

### Descuentos por Características Personales

Además de los descuentos por volumen, el sistema permite descuentos basados en características personales:

#### Tipos de Descuentos Personalizados
1. **Descuentos por Edad**:
   - Menores de 18 años: 5% adicional
   - Mayores de 65 años: 5% adicional
   - Discapacitados: 10% adicional

2. **Descuentos por Membresía**:
   - Membresía anual: 5% adicional
   - Membresía mensual: 2% adicional

3. **Descuentos por Actividad Frecuente**:
   - Más de 10 reservas mensuales: 3% adicional
   - Más de 20 reservas mensuales: 5% adicional

## Configuración Flexible

### Actualización Automática

El sistema permite actualizar la configuración sin necesidad de recompilación:

#### Proceso de Actualización
1. Modifica el archivo `passes.yml` con los nuevos valores
2. El sistema detecta automáticamente los cambios
3. Aplica las nuevas configuraciones automáticamente
4. No requiere reinicio del sistema

### Validación Automática

El sistema realiza validaciones automáticas:

#### Verificaciones Realizadas
- Validación de precios positivos
- Verificación de descuentos entre 0 y 1
- Comprobación de identificadores únicos
- Validación de formatos de datos

## Integración con el Sistema

### Sincronización Automática

#### Proceso de Sincronización
1. El sistema lee automáticamente `passes.yml` al iniciar
2. Se cargan los valores configurados en memoria
3. Se actualizan las pantallas de compra de bonos
4. Se aplican los descuentos calculados automáticamente

### Cálculo de Descuentos

#### Sistema de Cálculo
1. Aplicación automática del descuento por volumen
2. Adición de descuentos por características personales
3. Cálculo del precio final con todos los descuentos aplicados
4. Visualización clara del ahorro para el usuario

## Ejemplos de Configuración Avanzada

### Configuración Personalizada

```yaml
passes:
  - id: 5
    name: Paquete Básico
    price: 25.00
    discount: 0
    description: Para uso ocasional
    special_features: 
      - acceso_limited
  - id: 10
    name: Paquete Estándar
    price: 45.00
    discount: 0.10
    description: Ideal para usuarios regulares
    special_features:
      - acceso_completo
      - descuento_10%
  - id: 20
    name: Paquete Premium
    price: 80.00
    discount: 0.15
    description: Para usuarios frecuentes
    special_features:
      - acceso_completo
      - descuento_15%
      - prioridad_reservas
```

### Configuración de Descuentos Acumulables

```yaml
discounts:
  volume:
    5: 0
    10: 0.10
    20: 0.15
  personal:
    age:
      under_18: 0.05
      over_65: 0.05
      disabled: 0.10
    membership:
      annual: 0.05
      monthly: 0.02
    activity:
      monthly_10: 0.03
      monthly_20: 0.05
```

## Gestión de Configuración

### Versionado del Archivo

#### Procedimiento de Control de Versiones
1. Cada cambio en `passes.yml` se registra en el historial
2. Se mantienen copias de seguridad de configuraciones anteriores
3. Se permite deshacer cambios si es necesario
4. Se documentan los cambios realizados

### Backup y Recuperación

#### Procedimiento de Backup
1. Copia automática del archivo al iniciar el sistema
2. Backup diario del archivo de configuración
3. Registro de todas las modificaciones
4. Sistema de recuperación ante fallos

## Mejoras Continuas

### Actualización Automática de Precios

El sistema permite actualizaciones automáticas de precios:

#### Procedimiento de Actualización
1. Modificación en el archivo `passes.yml`
2. Validación automática de nuevos precios
3. Aplicación inmediata de cambios
4. Notificación a usuarios sobre cambios importantes

### Análisis de Uso de Bonos

#### Informes de Uso
- Análisis de qué paquetes son más comprados
- Identificación de tendencias de uso
- Evaluación de efectividad de descuentos
- Recomendaciones para ajuste de precios

## Consideraciones de Seguridad

### Protección del Archivo

#### Acceso Controlado
1. El archivo `passes.yml` tiene permisos restringidos
2. Solo usuarios autorizados pueden modificarlo
3. Registro completo de modificaciones
4. Verificación de integridad del archivo

### Validación de Datos

#### Controles de Seguridad
- Validación de formato de precios
- Comprobación de descuentos válidos
- Verificación de identificadores únicos
- Protección contra valores incorrectos

## Conclusión

La configuración flexible de bonos permite una gestión eficiente y adaptativa del sistema. Las características principales incluyen:

- **Sin necesidad de recompilación**: Cambios se aplican automáticamente
- **Sistema de descuentos progresivo**: Mayor descuento por volumen
- **Descuentos personalizados**: Adaptación a características individuales
- **Validación automática**: Garantía de integridad de configuraciones
- **Actualizaciones automáticas**: Flexibilidad para ajustar precios y ofertas

Este sistema proporciona una base sólida para la gestión eficiente de bonos mientras permite adaptaciones rápidas según las necesidades del club deportivo.