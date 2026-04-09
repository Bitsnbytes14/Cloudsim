package main.models;

/**
 * CustomHost represents a physical machine (PM) in the data center.
 * Each host has defined CPU (MIPS), RAM (MB), Bandwidth (MB/s), and storage.
 * This class tracks VM assignments and computes utilization metrics.
 */
public class CustomHost {

    private final int id;
    private final double totalMips;       // Total CPU capacity in MIPS
    private final int totalRam;           // Total RAM in MB
    private final long totalBw;           // Total Bandwidth in MB/s
    private final long totalStorage;      // Total storage in MB

    private double usedMips = 0;          // Currently allocated MIPS
    private int usedRam = 0;              // Currently allocated RAM
    private long usedBw = 0;             // Currently allocated BW
    private int vmCount = 0;             // Number of VMs hosted
    private boolean active = true;        // Whether this host is powered on

    // Power model constants (Watts)
    private final double pIdle;           // Power at 0% utilization
    private final double pMax;            // Power at 100% utilization

    public CustomHost(int id, double totalMips, int totalRam, long totalBw, long totalStorage) {
        this.id = id;
        this.totalMips = totalMips;
        this.totalRam = totalRam;
        this.totalBw = totalBw;
        this.totalStorage = totalStorage;

        // Default power model: idle=100W, max=200W (linear model)
        this.pIdle = 100.0;
        this.pMax = 200.0;
    }

    /**
     * Attempts to allocate resources for a VM on this host.
     * Returns true if allocation is successful, false otherwise.
     */
    public boolean allocateVm(CustomVm vm) {
        if (!canHost(vm)) {
            return false;
        }
        usedMips += vm.getMips();
        usedRam  += vm.getRam();
        usedBw   += vm.getBw();
        vmCount++;
        return true;
    }

    /**
     * Releases resources when a VM is deallocated/migrated from this host.
     */
    public void deallocateVm(CustomVm vm) {
        usedMips -= vm.getMips();
        usedRam  -= vm.getRam();
        usedBw   -= vm.getBw();
        vmCount--;
        // Guard against floating-point drift going negative
        if (usedMips < 0) usedMips = 0;
        if (usedRam  < 0) usedRam  = 0;
        if (usedBw   < 0) usedBw   = 0;
        if (vmCount  < 0) vmCount  = 0;
    }

    /**
     * Checks if this host has enough free resources to host the given VM.
     */
    public boolean canHost(CustomVm vm) {
        return active
            && (usedMips + vm.getMips()) <= totalMips
            && (usedRam  + vm.getRam())  <= totalRam
            && (usedBw   + vm.getBw())   <= totalBw;
    }

    // ── Utilization helpers ──────────────────────────────────────────────────

    /** CPU utilization as a fraction [0.0, 1.0] */
    public double getCpuUtilization() {
        return usedMips / totalMips;
    }

    /** Remaining free MIPS */
    public double getFreeMips() {
        return totalMips - usedMips;
    }

    /** Remaining free RAM in MB */
    public int getFreeRam() {
        return totalRam - usedRam;
    }

    // ── Power ────────────────────────────────────────────────────────────────

    /**
     * Current power consumption in Watts using a linear power model:
     *   P = P_idle + (P_max - P_idle) * utilization
     */
    public double getCurrentPower() {
        if (!active || vmCount == 0) return 0.0;   // Host powered off
        double util = getCpuUtilization();
        return pIdle + (pMax - pIdle) * util;
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────

    public int getId()           { return id; }
    public double getTotalMips() { return totalMips; }
    public int getTotalRam()     { return totalRam; }
    public long getTotalBw()     { return totalBw; }
    public long getTotalStorage(){ return totalStorage; }
    public double getUsedMips()  { return usedMips; }
    public int getUsedRam()      { return usedRam; }
    public long getUsedBw()      { return usedBw; }
    public int getVmCount()      { return vmCount; }
    public boolean isActive()    { return active; }
    public void setActive(boolean active) { this.active = active; }
    public double getPIdle()     { return pIdle; }
    public double getPMax()      { return pMax; }

    @Override
    public String toString() {
        return String.format("Host[%2d] CPU=%.0f/%.0f MIPS (%.1f%%)  RAM=%d/%d MB  VMs=%d  Active=%s",
            id, usedMips, totalMips, getCpuUtilization() * 100,
            usedRam, totalRam, vmCount, active);
    }
}
