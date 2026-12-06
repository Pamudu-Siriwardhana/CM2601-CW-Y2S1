package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

public abstract class Person {

    private final String name;
    private final String contact;

    protected Person(String name, String contact){
        if (name == null || name.trim().isEmpty()){
            throw new InvalidInputException("Name cannot be empty");
        }
        this.name = name.trim();
        this.contact = contact == null ? "" : contact.trim();
    }

    public abstract String getRole();

    public String getName(){
        return this.name;
    }
    public String getContact(){
        return this.contact;
    }

    @Override
    public String toString(){
        return name + " (" + getRole() + ")";
    }
}
