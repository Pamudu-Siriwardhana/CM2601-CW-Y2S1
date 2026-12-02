package wildliferescue.exception;

public class TeamUnavailableException extends RescueException{
    public TeamUnavailableException(String message){
        super("Team Unavailable: " + message);
    }
}
