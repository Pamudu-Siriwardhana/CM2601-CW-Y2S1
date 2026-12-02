package wildliferescue.exception;

public class DuplicateIncidentException extends RescueException {

    public DuplicateIncidentException(String incidentId) {
        super("Duplicate Incident ID: " + incidentId);
    }
}
