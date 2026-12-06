package wildliferescue.model;

public class TeamMember extends Person {

    private final String position;

    public TeamMember(String name, String position){
        super(name, "");
        this.position = (position == null || position.trim().isEmpty()) ? "Rescuer" : position.trim();
    }

    @Override
    public String getRole(){
        return position;
    }
}
