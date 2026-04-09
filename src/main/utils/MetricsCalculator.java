package main.utils;

import main.models.CustomHost;
import main.models.CustomVm;

import java.util.List;

/**
 * MetricsCalculator collects, calculates, and formats all simulation metrics.
 *
 * Metrics tracked:
 *  - Hosts used (active hosts with ≥1 VM)
 *  - Average CPU utilization across active hosts
 *  - Total energy consumption (Wh)
 *  - Number of VM migrations
 *  - SLA violations (hosts where CPU > SLA threshold)
 */
public class MetricsCalculator {

    // SLA threshold: if CPU utilization exceeds this, it's a violation
    public static final double SLA_THRESHOLD = 0.90;  // 90%

    private final String algorithmName;
    private final List<CustomHost> hosts;
    private final List<CustomVm>   vms;
    private final int migrations;

    public MetricsCalculator(String algorithmName,
                             List<CustomHost> hosts,
                             List<CustomVm>   vms,
                             int migrations) {
        this.algorithmName = algorithmName;
        this.hosts         = hosts;
        this.vms           = vms;
        this.migrations    = migrations;
    }

    /** Count hosts that have at least one VM assigned. */
    public int getHostsUsed() {
        return (int) hosts.stream()
            .filter(h -> h.getVmCount() > 0)
            .count();
    }

    /** Average CPU utilization across active hosts. */
    public double getAverageCpuUtilization() {
        List<CustomHost> active = hosts.stream()
            .filter(h -> h.getVmCount() > 0)
            .collect(java.util.stream.Collectors.toList());
        if (active.isEmpty()) return 0.0;
        return active.stream()
            .mapToDouble(CustomHost::getCpuUtilization)
            .average()
            .orElse(0.0);
    }

    /** Total energy consumed by all active hosts (Wh). */
    public double getTotalEnergy() {
        return PowerModel.computeTotalEnergy(hosts);
    }

    /**
     * Count SLA violations: hosts whose CPU utilization exceeds SLA_THRESHOLD.
     * In a real simulation this would track time-based violations;
     * here we report instantaneous violations at end of placement.
     */
    public int getSlaViolations() {
        return (int) hosts.stream()
            .filter(h -> h.getVmCount() > 0)
            .filter(h -> h.getCpuUtilization() > SLA_THRESHOLD)
            .count();
    }

    /** VMs that could not be placed on any host. */
    public int getUnplacedVms() {
        return (int) vms.stream()
            .filter(v -> !v.isPlaced())
            .count();
    }

    /**
     * Prints the full formatted metrics report for this algorithm run.
     */
    public void printReport() {
        int    hostsUsed   = getHostsUsed();
        double avgCpu      = getAverageCpuUtilization() * 100;
        double energy      = getTotalEnergy();
        int    slaViolat   = getSlaViolations();
        int    unplaced    = getUnplacedVms();

        String border = new String(new char[58]).replace("\0", "=");
        System.out.println("+" + border + "+");
        System.out.printf( "|  %-54s  |%n", "RESULTS: " + algorithmName);
        System.out.println("+" + border + "+");
        System.out.printf( "|  %-30s : %-21s|%n", "Total Hosts Available", hosts.size());
        System.out.printf( "|  %-30s : %-21s|%n", "Hosts Used (active)",   hostsUsed);
        System.out.printf( "|  %-30s : %-21s|%n", "Hosts Idle (powered off)",
                hosts.size() - hostsUsed);
        System.out.printf( "|  %-30s : %-21s|%n", "Total VMs",             vms.size());
        System.out.printf( "|  %-30s : %-21s|%n", "VMs Unplaced",          unplaced);
        System.out.println("+" + border + "+");
        System.out.printf( "|  %-30s : %-21s|%n", "Avg CPU Utilization",
                String.format("%.2f %%", avgCpu));
        System.out.printf( "|  %-30s : %-21s|%n", "Total Energy Consumed",
                String.format("%.2f Wh", energy));
        System.out.printf( "|  %-30s : %-21s|%n", "VM Migrations",         migrations);
        System.out.printf( "|  %-30s : %-21s|%n", "SLA Violations",        slaViolat);
        System.out.println("+" + border + "+");

        // Power breakdown table
        System.out.println("\n  Per-Host Power Breakdown:");
        PowerModel.printPowerBreakdown(hosts);
        System.out.println();
    }

    /**
     * Prints a compact one-line summary (useful for side-by-side comparison).
     */
    public String getSummaryLine() {
        return String.format("%-28s | Hosts=%2d | AvgCPU=%5.1f%% | Energy=%7.1f Wh | Migrations=%2d | SLA=%2d",
            algorithmName,
            getHostsUsed(),
            getAverageCpuUtilization() * 100,
            getTotalEnergy(),
            migrations,
            getSlaViolations());
    }
}
