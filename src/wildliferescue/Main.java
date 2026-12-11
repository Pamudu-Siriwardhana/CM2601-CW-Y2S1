package wildliferescue;

import wildliferescue.file.FileManager;
import wildliferescue.service.RescueCoordinator;
import wildliferescue.ui.ConsoleMenu;
import wildliferescue.ui.InputHelper;

import java.nio.file.Paths;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        FileManager fileManager = new FileManager(Paths.get("data"));
        RescueCoordinator coordinator = new RescueCoordinator(fileManager);
        ConsoleMenu menu = new ConsoleMenu(coordinator, new InputHelper(new Scanner(System.in)));
        try {
            menu.start();
        } catch (RuntimeException e) {
            fileManager.logError("Unexpected error: " + e);
            System.out.println("Unexpected error: " + e.getMessage() + ". See data/error_log.txt.");
        }
    }
}
