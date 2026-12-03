package wildliferescue.model;

import wildliferescue.exception.InvalidPriorityException;

import java.util.List;

public class RiskLevel extends NamedValue{

    public static final RiskLevel HIGH = new RiskLevel("HIGH", 20);
    public static final RiskLevel MEDIUM = new RiskLevel("MEDIUM", 10);
    public static final RiskLevel LOW = new RiskLevel("LOW", 5);

    private static final List<RiskLevel> VALUES = List.of(HIGH, MEDIUM, LOW);

    private final int points;

    private RiskLevel(String name, int points) {
        super(name);
        this.points = points;
    }

    public int getPoints() {
        return points;
    }

    public static List<RiskLevel> Values() {
        return VALUES;
    }

    public static RiskLevel fromText(String text){
        RiskLevel value = find(VALUES, text);
        if (value == null){
            throw new InvalidPriorityException("Missing or unknown Risk Level '" + text + "'");
        }
        return value;
    }
}
