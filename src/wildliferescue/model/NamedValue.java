package wildliferescue.model;

import java.util.List;

public class NamedValue {

    private final String name;

    protected NamedValue(String name){
        this.name = name;
    }

    public String getName(){
        return name;
    }

    @Override
    public String toString(){
        return name;
    }

    protected static <T extends NamedValue> T find(List<T> values, String text) {
        if (text == null){
            return null;
        }
        String key = text.trim().replace(' ', '_');
        for (T value : values){
            if (value.getName().equalsIgnoreCase(key)){
                return value;
            }
        }
        return null;
    }
}
