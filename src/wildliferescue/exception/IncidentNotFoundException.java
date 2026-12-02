package wildliferescue.exception;

public class IncidentNotFoundException extends RescueException{

    public IncidentNotFoundException(String incidentId) {
        super("Incident ID: " + incidentId);
    }
}
