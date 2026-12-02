package wildliferescue.exception;

public class DuplicateTeamException extends RescueException{

    public DuplicateTeamException(String teamId) {
        super("Duplicate Team ID: " + teamId);
    }
}
