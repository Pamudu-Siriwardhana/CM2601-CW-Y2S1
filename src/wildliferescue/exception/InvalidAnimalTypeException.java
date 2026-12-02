package wildliferescue.exception;

public class InvalidAnimalTypeException extends RescueException {

    public InvalidAnimalTypeException(String value){
        super("Invalid Animal Type: '" + value + "' . Use Bird, Mammal, Reptile or Amphibian.");
    }
}
