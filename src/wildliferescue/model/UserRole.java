package wildliferescue.model;

import java.util.List;

public class UserRole extends NamedValue{
    public static final UserRole REPORTER = new UserRole("REPORTER");
    public static final UserRole RESCUE_COORDINATOR = new UserRole("RESCUE_COORDINATOR");
    public static final UserRole RESCUE_TEAM = new UserRole("RESCUE_TEAM");

    private static final List<UserRole> VALUES = List.of(REPORTER, RESCUE_COORDINATOR, RESCUE_TEAM);

    private UserRole(String name){
        super(name);
    }

    public static List<UserRole> values(){
        return VALUES;
    }
}
