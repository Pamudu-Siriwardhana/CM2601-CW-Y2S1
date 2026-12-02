package wildliferescue.exception;

public class InvalidStatusTransitionException extends RescueException{

    public InvalidStatusTransitionException(String form, String to){
        super("Invalid Status Transition: " + form + " to " + to + ". ");
    }
}
