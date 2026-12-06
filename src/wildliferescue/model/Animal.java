package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

public class Animal {
    private final AnimalType type;
    private final AnimalCondition condition;
    private final int count;

    public Animal(AnimalType type, AnimalCondition condition, int count) {
        if (count < 1) {
            throw new InvalidInputException("Number of animals must be 1 or more (was " + count + ").");
        }
        this.type = type;
        this.condition = condition;
        this.count = count;
    }

    public AnimalType getType() {
        return type;
    }
    public AnimalCondition getCondition() {
        return condition;
    }

    public int getCount() {
        return count;
    }

    @Override
    public String toString() {
        return count + " x " + type + " (" + condition + ")";
    }
}
