package wildliferescue.model;

import wildliferescue.exception.InvalidAnimalTypeException;

import java.util.List;

public class AnimalType extends NamedValue{

    public static final AnimalType BIRD = new AnimalType("BIRD", "bird handling");
    public static final AnimalType MAMMAL = new AnimalType("MAMMAL", "mammal handling");
    public static final AnimalType REPTILE = new AnimalType("REPTILE", "reptile handling");
    public static final AnimalType AMPHIBIAN = new AnimalType("AMPHIBIAN", "amphibian handling");

    private static final List<AnimalType> VALUES = List.of(BIRD, MAMMAL, REPTILE, AMPHIBIAN);

    private final String requiredSkill;

    private AnimalType(String name, String requiredSkill){
        super(name);
        this.requiredSkill = requiredSkill;
    }

    public String getRequiredSkill(){
        return requiredSkill;
    }

    public static List<AnimalType> values(){
        return VALUES;
    }

    public static AnimalType fromText(String text){
        AnimalType value = find(VALUES, text);
        if(value == null){
            throw new InvalidAnimalTypeException(text);
        }
        return value;
    }
}
