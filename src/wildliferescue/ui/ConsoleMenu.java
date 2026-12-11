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

    private static final String LINE = "-".repeat(110);

    private static final String LIST = "[;,]";

    private final RescueCoordinator coordinator;
    private final InputHelper input;

    public ConsoleMenu(RescueCoordinator coordinator, InputHelper input) {
        this.coordinator = coordinator;
        this.input = input;
    }

    public void start() {
        System.out.println("==============================================");
        System.out.println("  URBAN WILDLIFE RESCUE COORDINATION SYSTEM");
        System.out.println("==============================================");
        loadData();
        boolean running = true;
        while (running) {
            System.out.println("\n===== MAIN MENU =====");
            System.out.println("1. Reporter");
            System.out.println("2. Rescue Coordinator");
            System.out.println("3. Rescue Team");
            System.out.println("0. Save and exit");
            int choice = input.readInt("Choose an option: ", 0, 3);
            if (choice == 1) {
                reporterMenu();
            } else if (choice == 2) {
                coordinatorMenu();
            } else if (choice == 3) {
                rescueTeamMenu();
            } else {
                running = false;
            }
        }
        saveAllWithRetry();
        System.out.println("Goodbye!");
    }

    private void reporterMenu() {
        while (true) {
            System.out.println("\n----- REPORTER -----");
            System.out.println("1. Report an incident");
            System.out.println("2. Check my incident");
            System.out.println("0. Back");
            int choice = input.readInt("Choose an option: ", 0, 2);
            if (choice == 0) {
                return;
            }
            try {
                if (choice == 1) {
                    reportIncident(UserRole.REPORTER);
                } else {
                    checkMyIncident();
                }
            } catch (RescueException e) {
                showError(e);
            }
        }
    }

    private void reportIncident(UserRole role) {
        System.out.println("\n--- Report Incident ---");
        if (role == UserRole.RESCUE_COORDINATOR) {
            System.out.println("(Recording a phone call: enter the caller's details as the contact details.)");
        }
        Reporter reporter = readReporter();
        AnimalType type = input.readValid("Animal type (Bird/Mammal/Reptile/Amphibian): ", AnimalType::fromText);
        AnimalCondition condition = input.readValid("Condition (Injured/Trapped/Abandoned/Displaced): ",
                AnimalCondition::fromText);
        int count = input.readInt("Number of animals: ", 1, 1000);
        String location = input.readValid("Location (street / area / landmark): ", text -> {
            if (text.isEmpty()) {
                throw new MissingLocationException();
            }
            return text;
        });
        RiskLevel risk = input.readValid("Location risk (High = road/rooftop/water, Medium, Low): ",
                RiskLevel::fromText);
        boolean danger = input.readYesNo("Is the animal in immediate danger?");
        Set<Equipment> requirements = Equipment.parseList(
                input.readLine("Special requirements, e.g. ladder;animal carrier (Enter for none): "), LIST);

        if (!input.readYesNo("Submit this report?")) {
            System.out.println("Report cancelled. No incident was created.");
            return;
        }
        RescueIncident incident = coordinator.reportIncident(new Animal(type, condition, count), location, risk,
                danger, requirements, reporter);
        if (coordinator.getLastFileError().isEmpty()) {
            System.out.println("\nIncident saved.");
        } else {
            System.out.println("\n  File error: " + coordinator.getLastFileError());
        }
        System.out.println("  Incident ID : " + incident.getIncidentId() + "   (keep this ID to check your report)");
        System.out.println("  Priority    : " + incident.getCategory() + " (score " + incident.getPriorityScore() + ")");
        System.out.println("  Status      : " + incident.getStatus());
    }

    private Reporter readReporter() {
        while (true) {
            String name = input.readLine("Reporter name: ");
            String contact = input.readLine("Contact phone or email: ");
            try {
                return new Reporter(name, contact);
            } catch (InvalidInputException e) {
                showError(e);
            }
        }
    }

    private void checkMyIncident() {
        String contact = input.readLine("Contact details you used in the report: ");
        viewOneIncident(UserRole.REPORTER, contact);
    }
}
