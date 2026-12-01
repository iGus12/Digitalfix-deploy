package cl.digitalfix.auditoria.excepcion;
public class ErrorRecuperableException extends RuntimeException {

    public ErrorRecuperableException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
