import java.util.List;

public class ScheduledProcess {
    public final String processName;
    public final List<Burst> bursts;

    public ScheduledProcess(String processName, List<Burst> bursts) {
        this.processName = processName;
        this.bursts = List.copyOf(bursts);
    }

    @Override
    public String toString() {
        return "\n\tprocessName='" + processName + '\'' +
                "\n\tbursts= " + bursts;
    }
}
