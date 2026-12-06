package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

import java.util.List;

public class ReportType extends NamedValue{

    public static final ReportType COMPLETED = new ReportType("COMPLETED");
    public static final ReportType PENDING = new ReportType("PENDING");
    public static final ReportType BOTH = new ReportType("BOTH");

    private static final List<ReportType> VALUES = List.of(COMPLETED, PENDING, BOTH);

    private ReportType(String name) {
        super(name);
    }

    public static List<ReportType> values() {
        return VALUES;
    }

    public static ReportType fromText(String text){
        ReportType value = find(VALUES, text);
        if(value == null){
            throw new InvalidInputException("Report type must be Completed, Pending or Both");
        }
        return value;
    }
}
