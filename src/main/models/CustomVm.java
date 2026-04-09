package main.models;

/**
 * CustomVm represents a Virtual Machine with defined resource requirements.
 * Each VM has a CPU demand (MIPS), RAM, Bandwidth, and storage.
 * The class also tracks which host the VM is placed on.
 */
public class CustomVm {

    private final int id;
    private final double mips;       // CPU demand in MIPS
    private final int ram;           // RAM requirement in MB
    private final long bw;           // Bandwidth requirement in MB/s
    private final long size;         // Storage requirement in MB
    private final String vmType;     // Descriptive label (Small/Medium/Large)

    private int hostId = -1;         // Host this VM is assigned to (-1 = unplaced)
    private boolean migrating = false;

    public CustomVm(int id, double mips, int ram, long bw, long size, String vmType) {
        this.id     = id;
        this.mips   = mips;
        this.ram    = ram;
        this.bw     = bw;
        this.size   = size;
        this.vmType = vmType;
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public int    getId()       { return id; }
    public double getMips()     { return mips; }
    public int    getRam()      { return ram; }
    public long   getBw()       { return bw; }
    public long   getSize()     { return size; }
    public String getVmType()   { return vmType; }
    public int    getHostId()   { return hostId; }
    public boolean isMigrating(){ return migrating; }

    public void setHostId(int hostId)       { this.hostId = hostId; }
    public void setMigrating(boolean val)   { this.migrating = val; }

    public boolean isPlaced() { return hostId >= 0; }

    @Override
    public String toString() {
        return String.format("VM[%2d|%-6s] CPU=%.0f MIPS  RAM=%4d MB  Host=%s",
            id, vmType, mips, ram, (hostId >= 0 ? String.valueOf(hostId) : "UNPLACED"));
    }
}
