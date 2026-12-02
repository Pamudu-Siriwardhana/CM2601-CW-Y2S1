package wildliferescue.exception;

public class InvalidCsvDataException extends RescueException{

    public InvalidCsvDataException(String fileName, int lineNumber, String reason){
        super(fileName + " line " + lineNumber + ": " + reason);
    }
}
