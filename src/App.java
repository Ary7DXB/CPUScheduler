public class App {
    public static void main(String[] args) {
        System.out.println("ThreadScheduler: CPU scheduler integration tests");
        System.out.println("=================================================");
        System.out.println();

        new SchedulerIntegrationTest().runAll();
    }
}
