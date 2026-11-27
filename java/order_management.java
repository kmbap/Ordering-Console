import java.util.Scanner;
import java.util.function.Predicate;

public class order_management {
    static boolean loop = true;
    static Scanner read = new Scanner(System.in);
    
    public static void main(String[] args) {
        do {
            menu(false);
            char opt = Character.toUpperCase(read.next().charAt(0));

            switch (opt) {
                case 'A': // Place Order
                    // Order order = new Order();
                    break;
                case 'B': // View Order
                    break;
                case 'C': // Cancel Order
                    break;
                case 'D': // Exit
                    loop = false;

                    print("\nThank you for using our service. Goodbye!\n");
                    break;
                case 'M':
                    print("\nEnter admin password: ");
                    boolean isAdmin = authPassword.test(read.next());

                    if (isAdmin) {
                        menu(true);
                    } else println("\tInvalid password. Please try again.\n");

                    break;
                default:
                    println("\tInvalid option. Please try again.");
                    break;
            }
        } while(loop);
    }

    static void println(Object msg) {
        System.out.println(msg);
    }

    static void print(Object msg) {
        System.out.print(msg);
    }

    // Admin Authentication
    static Predicate<String> authPassword = password -> password.equals("Admin123*");   

    // Menu
    public static void menu(boolean loggedIn) {
        if (loggedIn) {
            print("Select an option:\n" +
                "\t[A] Check Orders\n" +
                "\t[B] Check Inventory\n" +
                "\t[C] Update Order\n" +
                "\t[D] Exit\n" +
            ">>> ");
        } else {
            print("Select an option:\n" +
            "\t[A] Place Order\n" +
            "\t[B] View Order\n" +
            "\t[C] Cancel Order\n" +
            "\t[D] Exit\n" +
        ">>> ");
        }
    }
}
