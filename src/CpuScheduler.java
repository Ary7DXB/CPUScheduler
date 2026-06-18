import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;


public class CpuScheduler implements SchedulerInterface {  
	private String mode;
	private ReentrantLock lock;
	private LinkedList <ScheduledProcess> processQueue;
	private HashMap<String,LinkedList<Core>> waitQueue;
	
	// The following inner class below defines one Core object used by the monitor.
	// Each Core object stores the core type, core ID, its condition variable,
	// whether it has been released yet, and the process name assigned to it.

	public class Core {
		private String coreType;
		private int coreId;
		private Condition canProceed;
		private boolean released;
		private String processName;
		
		// The following constructor below creates a new Core object and sets up
		// its initial values before it is added into the waiting queue.
		
		public Core(String coreType,int coreId) {
			this.coreType = coreType;
			this.coreId = coreId;
			this.canProceed = lock.newCondition();
			this.released = false;
			this.processName = null;
		}
	}

    // Constructor
    public CpuScheduler(String mode) {
    	
        // FCFS = First Come First Served
        // SJF = Shortest Job First 
    	
    	this.mode = mode;
    	this.lock = new ReentrantLock();
    	this.processQueue = new LinkedList<>();
    	this.waitQueue = new HashMap<>();
    }
    
    // The following method below calculates the total burst time for one process.
    // It does this by adding together the burstTime value of each burst in the process.

    private int totalBurstTime(ScheduledProcess process) {
     	int totalTime = 0;
     	
     	// The following loop below goes through each burst in the process
     	// and keeps adding its burst time to the running total.
     	
     	for (Burst burst : process.bursts) {
     		totalTime = totalTime + burst.burstTime;
     	}
     	
     	// The following statement below returns the final total burst time of the process.
     	
     	return totalTime;
     	
    }
    
    // The following method below counts how many cores of each type are required for one process.
    // It stores the result in a HashMap where the key is the core type and the value is the number needed.

    private HashMap<String,Integer>  countCoresRequired(ScheduledProcess process) {
     	HashMap<String,Integer> coresNeeded = new HashMap<>();
     	
     	// The following loop below goes through each burst in the process
     	// and checks what core type that burst needs.
     	
     	for (Burst burst : process.bursts) {
     		String coreType = burst.coreType;
     		
     		// The following if statement below checks whether this core type
     		// has already been seen before in the HashMap.
     		
     		if (coresNeeded.containsKey(coreType)) {
     			coresNeeded.put(coreType,coresNeeded.get(coreType) + 1);
     		}
     		
     		// The following else statement below adds the core type into the HashMap
     		// for the first time and starts its count at 1.
     		
     		else {
     			coresNeeded.put(coreType,1);
     		}
     	}
     	
     	// The following statement below returns the final count of all core types needed for the process.
     	
     	return coresNeeded;
     	
    }
    
    // The following method below checks whether a process is runnable or not.
    // A process is runnable only if there are enough waiting cores of each required type.

    private boolean runnableProcess(ScheduledProcess process) {
     	boolean runnableProcessFlag = false;
     	HashMap<String,Integer> coresNeeded = countCoresRequired(process);
     	
     	// The following loop below goes through each core type needed by the process
     	// and checks whether enough waiting cores of that type are available.
     	
     	for (String coreType : coresNeeded.keySet()) {
     		int numberOfCoresNeeded = coresNeeded.get(coreType);
     		LinkedList<Core> coreList = waitQueue.get(coreType);
     		
     		// The following if statement below checks whether there are no waiting cores
     		// at all for the required core type. If so, the process cannot run yet.
     		
     		if (coreList == null) {
     			return runnableProcessFlag;
     		}
     		
     		// The following else if statement below checks whether there are some waiting cores,
     		// but not enough to satisfy the number required by the process.
     		
     		else if (coreList.size() < numberOfCoresNeeded) {
     			return runnableProcessFlag;
     		}
     	}
     	
     	// If all required core types have enough waiting cores,
     	// then the process is runnable and the flag is set to true.
     	
     	runnableProcessFlag = true;
     	return runnableProcessFlag;
     	
    }
    
    // The following method below finds a runnable process from the process queue.
    // The process that is chosen depends on whether the scheduling mode is FCFS or SJF.

    private ScheduledProcess findRunnableProcess() {
     	// The following if statement below checks whether the process queue is empty.
     	// If it is empty, then there is no runnable process to return.
     	
     	if (processQueue.isEmpty()) {
     		return null;
     	}
     	
     	// The following if statement below handles the FCFS mode.
     	// In FCFS, only the first process in the queue is checked.
     	
     	if (mode.equals("FCFS")) {
     		ScheduledProcess fcfsProcess = processQueue.getFirst();
         	
         	// The following if statement below checks whether the first process
         	// in the queue is runnable. If it is, then that process is returned.
         	
         	if (runnableProcess(fcfsProcess)) {
         		return fcfsProcess;
         	}
         	
         	// If the first process is not runnable, then no later process is allowed
         	// to run in FCFS, so null is returned.
         	
         	return null;
    
     	}
     	
     	// The following if statement below handles the SJF mode.
     	// In SJF, the runnable process with the shortest total burst time is chosen.
     	
     	if (mode.equals("SJF")) {
     		ScheduledProcess shortestProcess = null;
     		int shortestTime = 0;
     		
     		// The following loop below goes through all processes in the queue
     		// and checks which runnable process has the smallest total burst time.
     		
     		for (ScheduledProcess process : processQueue) {
     			if (runnableProcess(process)) {
     				int currentProcessTime = totalBurstTime(process);
     				
     				// The following if statement below handles the first runnable process found.
     				// It sets that process as the current shortest process.
     				
     				if (shortestProcess == null) {
     					shortestProcess = process;
     					shortestTime = currentProcessTime;
     				}
     				
     				// The following else if statement below replaces the current shortest process
     				// if another runnable process has a smaller total burst time.
     				
     				else if (currentProcessTime < shortestTime) {
     					shortestProcess = process;
     					shortestTime = currentProcessTime;
     				}
     			}
     		}
     		
     		// The following statement below returns the shortest runnable process found in SJF mode.
     		
     		return shortestProcess;
     		
     	}
     	
     	// The following statement below returns null if no valid scheduling mode matched
     	// or if no runnable process was found.
     	
     	return null;
     	
    }
    
    // The following method below releases the exact cores needed for the selected process.
    // It first collects the required cores from the waiting queues, and then releases them.

    private void releaseCores(ScheduledProcess process) {
     	HashMap<String,Integer> coresNeeded = countCoresRequired(process);
     	LinkedList<Core> coresToRelease = new LinkedList<>();
     	
     	// The following loop below goes through each core type required by the process
     	// and removes the correct number of waiting cores of that type from the wait queue.
     	
     	for (String coreType : coresNeeded.keySet()) {
     		int numberOfCoresNeeded = coresNeeded.get(coreType);
     		LinkedList<Core> coreList = waitQueue.get(coreType);
     		
     		// The following loop below removes the exact number of cores needed
     		// for this core type and adds them into the list of cores to release.
     		
     		for(int i=0; i<numberOfCoresNeeded; i++) {
     			Core core = coreList.removeFirst();
     			coresToRelease.add(core);
     		}
     		
     		// The following if statement below removes the core type from the wait queue
     		// if there are no more waiting cores of that type left.
     		
     		if (coreList.isEmpty()) {
     			waitQueue.remove(coreType);
     		}
     	}
     	
     	// The following loop below marks each selected core as released,
     	// assigns the process name to it, and signals its condition variable
     	// so that the waiting core thread can proceed.
     	
     	for (Core core : coresToRelease) {
     		core.released = true;
     		core.processName = process.processName;
     		core.canProceed.signal();
     	}
    }
    
    // The following method below keeps releasing processes while there is still
    // a runnable process available in the process queue.

    private void scheduleProcesses() {
     	ScheduledProcess process = findRunnableProcess();
     	
     	// The following while loop below keeps running as long as a runnable process
     	// is found. Each runnable process is released and then removed from the process queue.
     	
     	while (process != null) {
     		releaseCores(process);
     		processQueue.remove(process);
     		process = findRunnableProcess();
     	}
    }
    
    // The following method below accepts a list of processes and adds them into the process queue.
    // After adding the processes, it then checks whether any processes can now be released.

    @Override
    public void submitProcesses(List<ScheduledProcess> processes) {
     	lock.lock();
     	
     	try {
     		// The following if statement below checks whether the given process list is null.
     		// If it is null, then there are no processes to add, so the method returns immediately.
     		
     		if (processes == null) {
     			return;
     		}
     		
     		// The following loop below goes through each process in the list
     		// and adds each non-null process into the process queue.
     		
     		for (ScheduledProcess process : processes) {
     			if (process != null) {
     				processQueue.add(process);
     			}
     		}
     		
     		// The following method call below checks whether any processes in the queue
     		// now have enough waiting cores to be released.
     		
     		scheduleProcesses();
     		
     	}
     	
     	// The following finally block below makes sure that the lock is always released
     	// after the monitor has finished using the shared state.
     	
     	finally {
     		lock.unlock();
     	}
    }
    
    // The following method below adds a core into the waiting queue.
    // It places the core into the correct queue based on its core type.

    private void addCore(Core core) {
    	
     	// The following if statement below checks whether the wait queue
     	// already contains a queue for this core type.
     	// If it does not, a new empty LinkedList is created for that core type.
     	
     	if (!waitQueue.containsKey(core.coreType)) {
     		waitQueue.put(core.coreType,new LinkedList<>());
     	}
     	
     	// The following statement below adds the core into the waiting queue
     	// for its core type.
     	
     	waitQueue.get(core.coreType).add(core);
     	
    }
    
    // The following method below removes a core from the waiting queue.
    // It is used when a core should no longer remain in the wait queue.

    private void removeCore(Core core) {
     	LinkedList<Core> coreList = waitQueue.get(core.coreType);
     	
     	// The following if statement below checks whether a waiting list
     	// exists for the core's type before trying to remove it.
     	
     	if (coreList != null) {
     		coreList.remove(core);
     		
     		// The following if statement below checks whether the core list
     		// has become empty after removing the core.
     		// If it is empty, the core type is removed from the wait queue.
     		
     		if (coreList.isEmpty()) {
     			waitQueue.remove(core.coreType);
     		}
     	}
    }

    // The following method below is called by a core thread when it becomes available.
    // It adds the core into the wait queue, checks whether any processes can now be released,
    // and if not, the core waits until it is released as part of a complete process.

    @Override
    public String coreAvailable(String type, int ID) {
         lock.lock();
         
         try {
         	// The following statements below create a new Core object for the calling thread
         	// and add it into the waiting queue.
         	
         	Core core = new Core(type,ID);
         	addCore(core);
         	
         	// The following method call below checks whether the arrival of this core
         	// means that any waiting processes can now be released.
         	
         	scheduleProcesses();
         	
         	// The following while loop below keeps the core blocked until it has been released.
         	// The core will wait on its condition variable until another thread signals it.
         	
         	while(!core.released) {
         		try {
         			core.canProceed.await();
         		}
         		
         		// The following catch block below handles the case where the waiting core
         		// is interrupted. In that case, the core is removed from the wait queue
         		// and null is returned.
         		
         		catch (InterruptedException e) {
         			removeCore(core);
         			return null;
         		}
         	}
         	
         	// The following statement below returns the process name of the process
         	// that this core was released for.
         	
         	return core.processName;
         	
         }
         
         // The following finally block below makes sure that the lock is always released
         // after the monitor has finished using the shared state.
         
         finally {
         	lock.unlock();
         	
         }
 	}  
}
