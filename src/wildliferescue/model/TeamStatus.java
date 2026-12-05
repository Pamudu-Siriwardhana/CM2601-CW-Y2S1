package wildliferescue.model;

import wildliferescue.exception.InvalidTeamException;

import java.util.List;

public class TeamStatus extends NamedValue {

    public static final TeamStatus AVAILABLE = new TeamStatus("AVAILABLE");
    public static final TeamStatus ASSIGNED = new TeamStatus("ASSIGNED");
    public static final TeamStatus UNAVAILABLE = new TeamStatus("UNAVAILABLE");

    private static final List<TeamStatus> VALUES = List.of(AVAILABLE, ASSIGNED, UNAVAILABLE);

    private TeamStatus(String name) {
        super(name);
    }

    public static List<TeamStatus> values(){
        return VALUES;
    }

    public static TeamStatus fromText(String text){
        TeamStatus value = find(VALUES, text);
        if (value == null){
            throw new InvalidTeamException("Unknown Team Status: " + text);
        }
        return value;
    }
}
