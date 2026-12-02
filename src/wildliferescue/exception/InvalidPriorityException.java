package wildliferescue.exception;

public class InvalidPriorityException extends RescueException{

    public InvalidPriorityException(String message){
        super("Priority Invalid: " + message);
    }
}
