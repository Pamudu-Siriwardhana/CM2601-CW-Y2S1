package wildliferescue.model;

import java.util.LinkedHashSet;
import java.util.Set;

public class Equipment {

    private final String name;

    public Equipment(String name){
        this.name = name.trim().toLowerCase();
    }

    public String getName() {
        return name;
    }

    public static Set<Equipment> parseList(String text, String separator) {
        Set<Equipment> result = new LinkedHashSet<>();
        if (text == null) {
            return result;
        }
        for (String part : text.split(separator)) {
            if (!part.trim().isEmpty()){
                result.add(new Equipment(part));
            }
        }
        return result;
    }

    @Override
    public boolean equals(Object other){
        if (this == other){
            return true;
        }
        if (!(other instanceof Equipment)){
            return false;
        }
        return name.equals(((Equipment) other).name);
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }

    @Override
    public String toString() {
        return name;
    }
}
