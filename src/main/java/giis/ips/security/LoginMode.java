package giis.ips.security;

/**
 * Cómo se elige con qué usuario se usa la aplicación.
 */
public enum LoginMode {
    /** Herramienta de desarrollo: se cambia de usuario con el desplegable, sin contraseña. */
    DROPDOWN,
    /** Inicio de sesión normal: hay que entrar con correo y contraseña (socios y auditores). */
    LOGIN
}
