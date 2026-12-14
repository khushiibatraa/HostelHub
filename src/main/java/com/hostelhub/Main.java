package com.hostelhub;

import com.hostelhub.service.HostelService;
import com.hostelhub.ui.ConsoleApp;

import java.sql.SQLException;
import java.util.Scanner;
import com.hostelhub.config.DatabaseConnection;

/** Starts the console app or creates the first administrator account. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        if (isAdminSetup(args)) {
            createFirstAdmin();
            return;
        }

        new ConsoleApp().run();
    }

    private static boolean isAdminSetup(String[] args) {
        return args.length > 0 && "--setup-admin".equals(args[0]);
    }

    private static void createFirstAdmin() {
        Scanner scanner = new Scanner(System.in);
        HostelService service = new HostelService();

        System.out.print("Initial admin username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Initial admin password (12+ characters): ");
        String password = scanner.nextLine();

        try {
            boolean created = service.createInitialAdmin(username, password);
            if (created) {
                System.out.println("Admin account created.");
            } else {
                System.out.println("That username already exists.");
            }
        } catch (SQLException | IllegalArgumentException e) {
            System.out.println("Could not create the admin account: " + e.getMessage());
        }

        try (var connection = DatabaseConnection.getConnection()) {
    System.out.println("MySQL Connected Successfully!");
    System.out.println("Database: " +
        connection.getCatalog());
} catch (Exception e) {
    System.out.println("Database Connection Failed!");
    e.printStackTrace();
}
scanner.close();
    }
}