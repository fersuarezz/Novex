# Gestión de Bonos y Pagos

## Visión General

El módulo de gestión de bonos permite a los usuarios comprar paquetes de usos para las instalaciones del club deportivo. Incluye un sistema flexible de descuentos, gestión de saldos y vinculación con el sistema de reservas.

## Compra de Bonos

### Paquetes Disponibles
El sistema ofrece tres tipos de paquetes de bonos:

#### 1. Paquete de 5 Usos
- Precio base: [Valor específico según configuración]
- Ideal para usuarios ocasionales
- Fácil de gestionar para uso esporádico

#### 2. Paquete de 10 Usos
- Precio base: [Valor específico según configuración]
- Descuento por volumen
- Equilibrado entre costo y utilidad

#### 3. Paquete de 20 Usos
- Precio base: [Valor específico según configuración]
- Mayor descuento por volumen
- Más económico por uso individual

### Proceso de Compra
1. Selección del paquete de bonos
2. Verificación del saldo disponible en cuenta
3. Confirmación de compra
4. Aplicación automática de bonos a la cuenta del usuario
5. Generación de comprobante de compra

## Sistema de Descuentos

### Descuentos por Cantidad
- Descuento progresivo según el número de bonos comprados
- Sistema de escalas de descuento automáticas
- Visualización del descuento aplicado antes de la compra

### Descuentos por Características Personales
- Descuentos basados en edad (menores, mayores, discapacitados)
- Descuentos por tipo de membresía
- Descuentos por actividad física frecuente
- Descuentos por afiliación a clubes o asociaciones

### Sistema de Descuentos Acumulables
- Aplicación automática de múltiples descuentos
- Historial de descuentos aplicados
- Cálculo dinámico del precio final

## Gestión de Saldo

### Visualización del Saldo
- Panel de control con saldo actual de bonos
- Historial de compras y consumos
- Proyección del saldo futuro basado en uso previsto

### Notificaciones de Saldo
- Alertas cuando el saldo está bajo
- Recordatorios para reponer bonos
- Notificaciones sobre bonos próximos a vencer

### Transferencias entre Usuarios
- Sistema de transferencia de bonos entre usuarios autorizados
- Registro completo de transferencias
- Verificación de permisos antes de realizar transferencias

## Integración con el Sistema de Reservas

### Aplicación Automática de Bonos
- Selección automática de bonos disponibles al hacer una reserva
- Priorización de bonos según fecha de vencimiento
- Sistema de reservas que usa bonos cuando están disponibles

### Gestión de Reservas con Bonos
- Verificación automática de bonos antes de confirmar reserva
- Notificaciones automáticas de uso de bonos
- Registro completo de bonos consumidos en cada reserva

## Sistema de Devolución y Reembolso

### Devolución por Cancelación
- Devolución automática de bonos al cancelar una reserva
- Verificación del estado de la reserva antes de devolución
- Notificaciones automáticas de devolución

### Reembolsos por Errores
- Proceso para solicitar reembolsos por errores en compras
- Verificación de casos especiales
- Registro completo de reembolsos

## Gestión de Pagos

### Métodos de Pago Disponibles
- Pago con tarjeta de crédito/débito
- Pago mediante SEPA direct-debit (método preferido)
- Sistema de pagos seguros y protegidos

### Procesamiento de Pagos
- Integración con sistemas de pago seguro
- Confirmación automática de transacciones
- Registro completo de todas las transacciones financieras

### Facturación
- Generación automática de recibos de compra
- Detalles completos de cada transacción
- Opciones para exportar facturas en diferentes formatos

## Acceso por Roles

### Administradores
- Visualización completa de todas las transacciones de bonos
- Gestión avanzada de descuentos y precios
- Edición manual de saldos si es necesario
- Generación de reportes detallados de ventas

### Empleados
- Acceso a historial de bonos de usuarios
- Verificación de saldos antes de hacer reservas
- Registro de transacciones de bonos
- Gestión de devoluciones y reembolsos

### Socios/Usuarios
- Visualización de su propio saldo de bonos
- Historial de compras y consumos
- Solicitud de transferencias entre usuarios
- Acceso a información sobre descuentos disponibles

## Reportes y Estadísticas

### Ventas de Bonos
- Análisis de ventas por tipo de paquete
- Estadísticas de compras por usuario
- Comparativas de ventas en diferentes periodos

### Uso de Bonos
- Análisis del uso por tipo de instalación
- Estadísticas de consumo de bonos por usuario
- Identificación de patrones de uso frecuente

### Rentabilidad
- Análisis de rentabilidad de paquetes
- Estadísticas de retorno de inversión
- Proyecciones de ventas futuras

## Seguridad y Privacidad

### Control de Acceso
- Solo usuarios autorizados pueden gestionar bonos
- Verificación de permisos antes de cualquier acción
- Registro completo de todas las transacciones de bonos

### Datos Sensibles
- Protección de información financiera
- Acceso restringido a datos de pagos
- Auditoría completa de todas las transacciones

### Privacidad de Usuarios
- Respeto al derecho a la privacidad de usuarios
- Opciones para gestionar preferencias de notificación
- Protección de datos personales según normativas vigentes

## Configuración Flexible

### Archivo passes.yml
El sistema utiliza un archivo `passes.yml` para configurar los tipos y precios de bonos:

```yaml
passes:
  - id: 5
    name: Paquete de 5 usos
    price: 25.00
    discount: 0
  - id: 10
    name: Paquete de 10 usos
    price: 45.00
    discount: 0.10
  - id: 20
    name: Paquete de 20 usos
    price: 80.00
    discount: 0.15
```

### Personalización Sin Recompilación
- Configuración flexible sin necesidad de recompilación del sistema
- Actualizaciones automáticas al modificar el archivo
- Validación automática de configuración

## Integración con Otros Módulos

### Reservas
- Verificación automática de bonos antes de confirmar reserva
- Aplicación automática de bonos al hacer reservas
- Registro completo de uso de bonos en cada reserva

### Facturación
- Generación de recibos para compras de bonos
- Integración con sistema de facturación
- Registro de transacciones financieras

### Personal
- Sistema de descuentos basados en rol de personal
- Gestión de bonos para empleados especiales
- Acceso a información privilegiada sobre bonos