package wildliferescue.model;

import wildliferescue.exception.InvalidPriorityException;

import java.util.List;

public class PriorityCategory extends NamedValue {

    public static final PriorityCategory CRITICAL = new PriorityCategory("CRITICAL", 1, 70);
    public static final PriorityCategory HIGH = new PriorityCategory("HIGH", 2, 50);
    public static final PriorityCategory MEDIUM = new PriorityCategory("MEDIUM", 3, 30);
    public static final PriorityCategory LOW = new PriorityCategory("LOW", 4, 0);

    private static final List<PriorityCategory> VALUES = List.of(CRITICAL, HIGH, MEDIUM, LOW);

    private final int rank;
    private final int minScore;

    private PriorityCategory(String name, int rank, int minScore) {
        super(name);
        this.rank = rank;
        this.minScore = minScore;
    }

    public int getRank(){
        return rank;
    }

    public int getMinScore(){
        return minScore;
    }

    public static List<PriorityCategory> values() {
        return VALUES;
    }

    public static PriorityCategory fromScore(int score){
        if(score < 0){
            throw new InvalidPriorityException("Score cannot be negative (" + score + ")");
        }
        for (PriorityCategory category : VALUES){
            if (score >= category.minScore){
                return category;
            }
        }
        return LOW;
    }

    public static PriorityCategory fromText(String text){
        PriorityCategory value = find(VALUES, text);
        if (value == null){
            throw new InvalidPriorityException("Unknown priority category: " + text);
        }
        return value;
    }
}
