package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

import java.util.List;

public final class IncidentStatus extends NamedValue{

    public static final IncidentStatus PENDING_ASSIGNMENT = new IncidentStatus("PENDING_ASSIGNMENT");
    public static final IncidentStatus ASSIGNED = new IncidentStatus("ASSIGNED");
    public static final IncidentStatus IN_PROGRESS = new IncidentStatus("IN_PROGRESS");
    public static final IncidentStatus COMPLETED = new IncidentStatus("COMPLETED");
    public static final IncidentStatus CANCELLED = new IncidentStatus("CANCELLED");

    private static final List<IncidentStatus> VALUES = List.of(PENDING_ASSIGNMENT,ASSIGNED, IN_PROGRESS, COMPLETED, CANCELLED);

    private IncidentStatus(String name) {
        super(name);
    }

    public static List<IncidentStatus> values(){
        return VALUES;
    }

    public boolean canMoveTo(IncidentStatus next){
        if (this == PENDING_ASSIGNMENT){
            return next == ASSIGNED || next == CANCELLED;
        }
        if (this == ASSIGNED){
            return next == IN_PROGRESS || next == PENDING_ASSIGNMENT || next == CANCELLED;
        }
        if (this == IN_PROGRESS){
            return next == COMPLETED || next == PENDING_ASSIGNMENT || next == CANCELLED;
        }
        return false;
    }

    public boolean isActive(){
        return this == ASSIGNED || this == IN_PROGRESS;
    }

    public static IncidentStatus fromText(String text){
        IncidentStatus value = find(VALUES, text);
        if (value == null){
            throw new InvalidInputException("Unknown IncidentStatus: " + text);
        }
        return value;
    }

    @Override
    public String toString(){
        StringBuilder text = new StringBuilder();
        for (String word : getName().split("_")){
            text.append(word.charAt(0)).append(word.substring(1).toLowerCase()).append(' ');
        }
        return text.toString().trim();
    }
}