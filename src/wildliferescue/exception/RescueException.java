package wildliferescue.exception;

public class RescueException extends RuntimeException {

    public RescueException(String message) {
        super(message);
    }

    public RescueException(String message, Throwable cause) {
        super(message, cause);
    }

}
