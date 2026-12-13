package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.InvalidPriorityException;

import java.util.List;

public class AnimalCondition extends NamedValue{

    public static final AnimalCondition INJURED = new AnimalCondition("INJURED", 30);
    public static final AnimalCondition TRAPPED = new AnimalCondition("TRAPPED", 25);
    public static final AnimalCondition ABANDONED = new AnimalCondition("ABANDONED", 20);
    public static final AnimalCondition DISPLACED = new AnimalCondition("DISPLACED", 10);

    private static final List<AnimalCondition> VALUES = List.of(INJURED, TRAPPED, ABANDONED, DISPLACED);

    private final int points;

    private AnimalCondition(String name, int points) {
        super(name);
        this.points = points;
    }

    public int getPoints() {
        return points;
    }

    public static List<AnimalCondition> values(){
        return VALUES;
    }

    public static AnimalCondition fromText(String text){
        AnimalCondition value = find(VALUES, text);
        if(value == null){
            throw new InvalidPriorityException("Unknown condition '" + text + "'");
            throw new InvalidInputException("Unknown condition '" + text + "'");
        }
        return value;
    }
}
