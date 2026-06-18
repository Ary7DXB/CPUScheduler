public class Burst {
    public final String coreType;
    public final Integer burstTime;

    public Burst(String coreType, Integer burstTime) {
        this.coreType = coreType;
        this.burstTime = burstTime;
    }

    @Override
    public String toString() {
        return "Burst{" +
                "coreType='" + coreType + '\'' +
                ", burstTime=" + burstTime +
                '}';
    }
}
