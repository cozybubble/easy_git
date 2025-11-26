package gitlet;

/**
 * Driver class for Gitlet, a subset of the Git version-control system.
 *
 * @author TODO
 */
public class Main {

    /**
     * Usage: java gitlet.Main ARGS, where ARGS contains
     * <COMMAND> <OPERAND1> <OPERAND2> ...
     */
    public static void main(String[] args) {
        // TODO: what if args is empty?
        if (args.length == 0) {
            System.out.println("Please enter a command.");
        }
        String firstArg = args[0];
        switch (firstArg) {
            case "init":
                Repository.init();
                break;
            case "add":
                String fileName = args[1];
                Repository.add(fileName);
                break;
            case "log":
                Repository.log();
                break;
            case "global-log":
                Repository.GlobalLog();
                break;
            case "commit":
                String message = args[1];
                Repository.Commit(message);
                break;
            case "rm":
                String file = args[1];
                Repository.Remove(file);
                break;
            case "find":
                String word = args[1];
                Repository.Find(word);
                break;
            case "status":
                Repository.Status();
                break;
            case "checkout":
                int argsLen = args.length - 1;
                if (argsLen == 2) {
                    Repository.CheckoutFile(args[2], null);
                } else if (argsLen == 3) {
                    Repository.CheckoutFile(args[3], args[1]);
                }
                break;
            default:
                System.out.println("No command with that name exists.");
                break;
        }
    }
}
