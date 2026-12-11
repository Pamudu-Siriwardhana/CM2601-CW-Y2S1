package wildliferescue.ui;

mport wildliferescue.exception.FileOperationException;
import wildliferescue.exception.IncidentNotFoundException;
import wildliferescue.exception.InvalidInputException;
import wildliferescue.exception.InvalidStatusTransitionException;
import wildliferescue.exception.InvalidTeamException;
import wildliferescue.exception.MissingEquipmentException;
import wildliferescue.exception.MissingLocationException;
import wildliferescue.exception.RescueException;
import wildliferescue.exception.TeamUnavailableException;
import wildliferescue.model.Animal;
import wildliferescue.model.AnimalCondition;
import wildliferescue.model.AnimalType;
import wildliferescue.model.Equipment;
import wildliferescue.model.IncidentStatus;
import wildliferescue.model.PriorityCategory;
import wildliferescue.model.ReportType;
import wildliferescue.model.Reporter;
import wildliferescue.model.RescueIncident;
import wildliferescue.model.RescueTeam;
import wildliferescue.model.RiskLevel;
import wildliferescue.model.TeamMember;
import wildliferescue.model.TeamStatus;
import wildliferescue.model.UserRole;
import wildliferescue.service.RescueCoordinator;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ConsoleMenu {
}
