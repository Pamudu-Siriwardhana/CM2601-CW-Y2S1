package wildliferescue.exception;

public class AccessDeniedException extends RescueException{

    public AccessDeniedException(String message){
        super("Access Denied: " + message);
    }
}
