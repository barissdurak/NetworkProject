package ProjectDocuments.bdd;

public final class Step {
    private Step() {}

    public static void run(String title, Runnable action) {
        System.out.println("➡️ " + title);
        action.run();
        System.out.println("   ✓ " + title);
    }
}
