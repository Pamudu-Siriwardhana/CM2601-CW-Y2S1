package wildliferescue.exception;

public class MissingEquipmentException extends RescueException{
    public MissingEquipmentException(String message){
        super("Required Equipment missing: " + message);
    }
}
