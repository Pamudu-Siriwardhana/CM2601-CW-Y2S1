package wildliferescue.exception;

public class InvalidTeamException extends RescueException{

    public InvalidTeamException(String message){
        super("Invalid Team Information: " + message);
    }
}
