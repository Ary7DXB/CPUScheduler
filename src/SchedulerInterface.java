import java.util.List;

public interface SchedulerInterface {
    void submitProcesses(List<ScheduledProcess> processes);
    String coreAvailable(String coreType, int coreId);
}
