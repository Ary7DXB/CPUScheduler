import java.util.ArrayList;
import java.util.List;

public class SchedulerIntegrationTest {
    private int passed;
    private int failed;

    private static void pause() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static List<CoreThread> startCpuCores(CpuScheduler scheduler, int count) {
        List<CoreThread> cores = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            CoreThread core = new CoreThread(scheduler, "CPU", i);
            cores.add(core);
            core.start();
        }
        return cores;
    }

    private static List<CoreThread> startIoCores(CpuScheduler scheduler, int count) {
        List<CoreThread> cores = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            CoreThread core = new CoreThread(scheduler, "IO", i);
            cores.add(core);
            core.start();
        }
        return cores;
    }

    private static void startCore(CoreThread core) {
        core.start();
    }

    private static int countScheduled(List<CoreThread> cores) {
        int total = 0;
        for (CoreThread core : cores) {
            if (core.scheduled) {
                total++;
            }
        }
        return total;
    }

    private static int countAssignedToProcess(List<CoreThread> cores, String processName) {
        int total = 0;
        for (CoreThread core : cores) {
            if (core.scheduled && processName.equals(core.assignedProcess)) {
                total++;
            }
        }
        return total;
    }

    private void assertEquals(String label, int expected, int actual) {
        if (expected == actual) {
            passed++;
            System.out.println("  [PASS] " + label + ": " + actual);
        } else {
            failed++;
            System.out.println("  [FAIL] " + label + ": expected " + expected + ", got " + actual);
        }
    }

    public void runAll() {
        passed = 0;
        failed = 0;

        testSingleProcessBlocksUntilCoresReady();
        testTwoProcessesWithCoresRegisteredFirst();
        testTwoProcessesSubmittedBeforeCores();
        testMixedSubmissionOrderFcfs();
        testMixedSubmissionOrderWithProcessAssignment();
        testShortestProcessFirstScheduling();

        System.out.println();
        System.out.println("Summary: " + passed + " passed, " + failed + " failed");
    }

    public void testSingleProcessBlocksUntilCoresReady() {
        System.out.println("FCFS: single process, cores register first");
        CpuScheduler scheduler = new CpuScheduler("FCFS");
        List<CoreThread> cores = new ArrayList<>();

        cores.addAll(startCpuCores(scheduler, 6));
        cores.addAll(startIoCores(scheduler, 2));
        pause();

        ScheduledProcess processA = new ScheduledProcess(
                "process-a",
                List.of(new Burst("CPU", 1), new Burst("CPU", 1)));

        scheduler.submitProcesses(List.of(processA));
        pause();

        assertEquals("cores scheduled", 2, countScheduled(cores));
        System.out.println();
    }

    public void testTwoProcessesWithCoresRegisteredFirst() {
        System.out.println("FCFS: two processes, cores register first");
        CpuScheduler scheduler = new CpuScheduler("FCFS");
        List<CoreThread> cores = new ArrayList<>();

        cores.addAll(startCpuCores(scheduler, 6));
        cores.addAll(startIoCores(scheduler, 2));
        pause();

        ScheduledProcess processA = new ScheduledProcess(
                "process-a",
                List.of(
                        new Burst("CPU", 5),
                        new Burst("CPU", 3),
                        new Burst("CPU", 3),
                        new Burst("IO", 3)));

        ScheduledProcess processB = new ScheduledProcess(
                "process-b",
                List.of(new Burst("CPU", 5), new Burst("CPU", 3)));

        scheduler.submitProcesses(List.of(processA, processB));
        pause();

        assertEquals("cores scheduled", 6, countScheduled(cores));
        System.out.println();
    }

    public void testTwoProcessesSubmittedBeforeCores() {
        System.out.println("FCFS: processes submitted before cores register");
        CpuScheduler scheduler = new CpuScheduler("FCFS");
        List<CoreThread> cores = new ArrayList<>();

        ScheduledProcess processA = new ScheduledProcess(
                "process-a",
                List.of(
                        new Burst("CPU", 5),
                        new Burst("CPU", 3),
                        new Burst("CPU", 3),
                        new Burst("IO", 3)));

        ScheduledProcess processB = new ScheduledProcess(
                "process-b",
                List.of(new Burst("CPU", 5), new Burst("CPU", 3)));

        scheduler.submitProcesses(List.of(processA, processB));
        pause();

        cores.addAll(startCpuCores(scheduler, 6));
        cores.addAll(startIoCores(scheduler, 2));
        pause();

        assertEquals("cores scheduled", 6, countScheduled(cores));
        System.out.println();
    }

    public void testMixedSubmissionOrderFcfs() {
        System.out.println("FCFS: interleaved process and core registration");
        CpuScheduler scheduler = new CpuScheduler("FCFS");
        List<CoreThread> cores = new ArrayList<>();

        ScheduledProcess processA = new ScheduledProcess(
                "process-a",
                List.of(
                        new Burst("CPU", 5),
                        new Burst("CPU", 3),
                        new Burst("CPU", 3),
                        new Burst("IO", 3)));

        ScheduledProcess processB = new ScheduledProcess(
                "process-b",
                List.of(new Burst("CPU", 5), new Burst("CPU", 3)));

        ScheduledProcess processC = new ScheduledProcess(
                "process-c",
                List.of(new Burst("CPU", 2), new Burst("IO", 2)));

        scheduler.submitProcesses(List.of(processA));
        pause();

        cores.addAll(startCpuCores(scheduler, 2));
        CoreThread io1 = new CoreThread(scheduler, "IO", 1);
        cores.add(io1);
        startCore(io1);
        pause();

        scheduler.submitProcesses(List.of(processB));
        pause();

        for (int i = 3; i <= 5; i++) {
            CoreThread core = new CoreThread(scheduler, "CPU", i);
            cores.add(core);
            startCore(core);
        }
        pause();

        scheduler.submitProcesses(List.of(processC));
        pause();

        CoreThread cpu6 = new CoreThread(scheduler, "CPU", 6);
        cores.add(cpu6);
        startCore(cpu6);

        CoreThread io2 = new CoreThread(scheduler, "IO", 2);
        cores.add(io2);
        startCore(io2);
        pause();

        assertEquals("cores scheduled", 8, countScheduled(cores));
        System.out.println();
    }

    public void testMixedSubmissionOrderWithProcessAssignment() {
        System.out.println("FCFS: interleaved registration with process assignment checks");
        CpuScheduler scheduler = new CpuScheduler("FCFS");
        List<CoreThread> cores = new ArrayList<>();

        ScheduledProcess processA = new ScheduledProcess(
                "process-a",
                List.of(
                        new Burst("CPU", 5),
                        new Burst("CPU", 3),
                        new Burst("CPU", 3),
                        new Burst("IO", 3)));

        ScheduledProcess processB = new ScheduledProcess(
                "process-b",
                List.of(new Burst("CPU", 5), new Burst("CPU", 3)));

        ScheduledProcess processC = new ScheduledProcess(
                "process-c",
                List.of(new Burst("CPU", 2), new Burst("IO", 2)));

        scheduler.submitProcesses(List.of(processA));
        pause();

        cores.addAll(startCpuCores(scheduler, 2));
        CoreThread io1 = new CoreThread(scheduler, "IO", 1);
        cores.add(io1);
        startCore(io1);
        pause();

        scheduler.submitProcesses(List.of(processB));
        pause();

        for (int i = 3; i <= 5; i++) {
            CoreThread core = new CoreThread(scheduler, "CPU", i);
            cores.add(core);
            startCore(core);
        }
        pause();

        scheduler.submitProcesses(List.of(processC));
        pause();

        CoreThread cpu6 = new CoreThread(scheduler, "CPU", 6);
        cores.add(cpu6);
        startCore(cpu6);

        CoreThread io2 = new CoreThread(scheduler, "IO", 2);
        cores.add(io2);
        startCore(io2);
        pause();

        assertEquals("cores scheduled", 8, countScheduled(cores));
        assertEquals("process-a assignments", 4, countAssignedToProcess(cores, "process-a"));
        assertEquals("process-b assignments", 2, countAssignedToProcess(cores, "process-b"));
        assertEquals("process-c assignments", 2, countAssignedToProcess(cores, "process-c"));
        System.out.println();
    }

    public void testShortestProcessFirstScheduling() {
        System.out.println("SJF: shortest runnable process preferred under partial availability");
        CpuScheduler scheduler = new CpuScheduler("SJF");
        List<CoreThread> cores = new ArrayList<>();

        ScheduledProcess processA = new ScheduledProcess(
                "process-a",
                List.of(new Burst("CPU", 10), new Burst("CPU", 10)));

        ScheduledProcess processB = new ScheduledProcess(
                "process-b",
                List.of(new Burst("CPU", 4), new Burst("IO", 4)));

        ScheduledProcess processC = new ScheduledProcess(
                "process-c",
                List.of(new Burst("CPU", 1)));

        scheduler.submitProcesses(List.of(processA));
        pause();

        CoreThread cpu1 = new CoreThread(scheduler, "CPU", 1);
        cores.add(cpu1);
        startCore(cpu1);
        pause();

        scheduler.submitProcesses(List.of(processB));
        pause();

        scheduler.submitProcesses(List.of(processC));
        pause();

        assertEquals("cores scheduled (partial)", 1, countScheduled(cores));
        assertEquals("process-c assignments (partial)", 1, countAssignedToProcess(cores, "process-c"));
        assertEquals("process-b assignments (partial)", 0, countAssignedToProcess(cores, "process-b"));
        assertEquals("process-a assignments (partial)", 0, countAssignedToProcess(cores, "process-a"));

        CoreThread io1 = new CoreThread(scheduler, "IO", 1);
        cores.add(io1);
        startCore(io1);

        CoreThread cpu2 = new CoreThread(scheduler, "CPU", 2);
        cores.add(cpu2);
        startCore(cpu2);

        CoreThread cpu3 = new CoreThread(scheduler, "CPU", 3);
        cores.add(cpu3);
        startCore(cpu3);
        pause();

        assertEquals("cores scheduled (final)", 3, countScheduled(cores));
        assertEquals("process-c assignments (final)", 1, countAssignedToProcess(cores, "process-c"));
        assertEquals("process-b assignments (final)", 2, countAssignedToProcess(cores, "process-b"));
        assertEquals("process-a assignments (final)", 0, countAssignedToProcess(cores, "process-a"));
        System.out.println();
    }
}
