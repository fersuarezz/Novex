package giis.ips.controller.employee;

/**
 * La contraseña nueva de un empleado, tal como se muestra al administrador una sola vez.
 */
public record PasswordResetResponse(String mensaje, String password) {
}
