package wildliferescue.exception;

public class MissingLocationException extends RescueException{
    public MissingLocationException() {
        super("Location is required. Enter the nearest street, area or landmark.");
    }
}
