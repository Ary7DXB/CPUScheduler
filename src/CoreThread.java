public class CoreThread extends Thread {
    public final String coreType;
    public final int coreId;
    private final CpuScheduler scheduler;
    public volatile boolean scheduled;
    public volatile String assignedProcess;

    public CoreThread(CpuScheduler scheduler, String coreType, int coreId) {
        this.scheduler = scheduler;
        this.coreType = coreType;
        this.coreId = coreId;
        this.scheduled = false;
        this.assignedProcess = null;
        setName("Core-" + coreType + "-" + coreId);
    }

    @Override
    public void run() {
        assignedProcess = scheduler.coreAvailable(coreType, coreId);
        scheduled = true;
    }
}
