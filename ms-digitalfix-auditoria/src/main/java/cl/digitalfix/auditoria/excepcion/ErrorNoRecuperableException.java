package cl.digitalfix.auditoria.excepcion;
public class ErrorNoRecuperableException extends RuntimeException {

    public ErrorNoRecuperableException(String mensaje) {
        super(mensaje);
    }

    public ErrorNoRecuperableException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
