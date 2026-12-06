package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

public class Reporter extends Person {

    public Reporter(String name, String contact){
        super(name, contact);
        if (getContact().isEmpty()){
            throw new InvalidInputException("Reporter contact details are required.");
        }
    }

    @Override
    public String getRole() {
        return "Reporter";
    }
}
