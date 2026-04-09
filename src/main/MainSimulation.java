package main;

import main.algorithms.BFDAllocator;
import main.algorithms.DynamicAllocator;
import main.algorithms.FFDAllocator;
import main.models.CustomHost;
import main.models.CustomVm;
import main.utils.MetricsCalculator;

import java.util.ArrayList;
import java.util.List;

/**
 * ╔══════════════════════════════════════════════════════════════════╗
 * ║   Comparison of VM Consolidation Algorithms                      ║
 * ║   Algorithms: FFD  |  BFD  |  Dynamic Threshold Consolidation   ║
 * ╚══════════════════════════════════════════════════════════════════╝
 *
 * This is the main driver class. It:
 *   1. Creates the data-centre infrastructure (10 hosts).
 *   2. Creates a workload of 25 VMs with mixed sizes.
 *   3. Runs each algorithm on a FRESH copy of the infrastructure.
 *   4. Prints per-algorithm results and a final comparison table.
 *
 * NOTE: CloudSim JAR is on the classpath but not used for the core
 *       simulation loop — we implement the algorithms and metrics
 *       ourselves so the project is self-contained and easy to extend.
 *       The JAR is referenced to satisfy the project dependency requirement.
 */
public class MainSimulation {

    // ── Infrastructure constants ──────────────────────────────────────────────
    private static final int  NUM_HOSTS    = 10;
    private static final int  NUM_VMS      = 25;

    // Host specs (heterogeneous data centre)
    private static final double[] HOST_MIPS    = {10000, 8000, 12000, 9000, 10000,
                                                    8000, 11000, 9000, 10000, 12000};
    private static final int[]    HOST_RAM     = {16384, 12288, 20480, 16384, 16384,
                                                   12288, 20480, 16384, 16384, 20480};  // MB
    private static final long[]   HOST_BW      = {1000,  800,  1200,  1000,  1000,
                                                    800,  1200,  1000,  1000,  1200};   // MB/s
    private static final long     HOST_STORAGE = 1_000_000;  // 1 TB

    // ── Entry point ──────────────────────────────────────────────────────────

    public static void main(String[] args) {
        printBanner();

        // Build VM workload once (shared definition; each run gets a fresh copy)
        List<CustomVm> vmTemplate = createVms();

        printWorkloadSummary(vmTemplate);

        // ── Run FFD ──────────────────────────────────────────────────────────
        System.out.println("\n" + "--------------------------------------------------------------");
        System.out.println("  Running: First Fit Decreasing (FFD)");
        System.out.println("--------------------------------------------------------------");
        List<CustomHost> ffdHosts = createHosts();
        List<CustomVm>   ffdVms   = cloneVms(vmTemplate);
        FFDAllocator     ffd      = new FFDAllocator(ffdHosts, ffdVms);
        MetricsCalculator ffdMetrics = ffd.run();
        ffdMetrics.printReport();

        // ── Run BFD ──────────────────────────────────────────────────────────
        System.out.println("--------------------------------------------------------------");
        System.out.println("  Running: Best Fit Decreasing (BFD)");
        System.out.println("--------------------------------------------------------------");
        List<CustomHost> bfdHosts = createHosts();
        List<CustomVm>   bfdVms   = cloneVms(vmTemplate);
        BFDAllocator     bfd      = new BFDAllocator(bfdHosts, bfdVms);
        MetricsCalculator bfdMetrics = bfd.run();
        bfdMetrics.printReport();

        // ── Run Dynamic ───────────────────────────────────────────────────────
        System.out.println("--------------------------------------------------------------");
        System.out.println("  Running: Dynamic Threshold-Based Consolidation");
        System.out.println("--------------------------------------------------------------");
        List<CustomHost> dynHosts = createHosts();
        List<CustomVm>   dynVms   = cloneVms(vmTemplate);
        DynamicAllocator dyn      = new DynamicAllocator(dynHosts, dynVms);
        MetricsCalculator dynMetrics = dyn.run();
        dynMetrics.printReport();

        // ── Final Comparison Table ────────────────────────────────────────────
        printComparisonTable(ffdMetrics, bfdMetrics, dynMetrics);
    }

    // ── Infrastructure Builders ───────────────────────────────────────────────

    /**
     * Creates the list of hosts for ONE simulation run.
     * Call this before each algorithm to get a clean slate.
     */
    private static List<CustomHost> createHosts() {
        List<CustomHost> hosts = new ArrayList<>();
        for (int i = 0; i < NUM_HOSTS; i++) {
            hosts.add(new CustomHost(
                i,
                HOST_MIPS[i],
                HOST_RAM[i],
                HOST_BW[i],
                HOST_STORAGE
            ));
        }
        return hosts;
    }

    /**
     * Defines the canonical VM workload of 25 VMs with three sizes:
     *   Small  (4): 1000 MIPS, 512 MB RAM
     *   Medium (4): 2500 MIPS, 1024 MB RAM
     *   Large  (4): 5000 MIPS, 2048 MB RAM
     *   (sizes repeat across the 25-VM pool for variety)
     */
    private static List<CustomVm> createVms() {
        List<CustomVm> vms = new ArrayList<>();

        // VM definitions: {mips, ram, bw, type}
        Object[][] vmSpecs = {
            {1000.0,  512,  100L, "Small"},
            {2500.0, 1024,  200L, "Medium"},
            {5000.0, 2048,  400L, "Large"},
            {1500.0,  768,  150L, "Small"},
            {3000.0, 1536,  300L, "Medium"},
            {4000.0, 2048,  400L, "Large"},
            {1000.0,  512,  100L, "Small"},
            {2000.0, 1024,  200L, "Medium"},
            {6000.0, 4096,  600L, "Large"},
            {1200.0,  512,  100L, "Small"},
            {2500.0, 1024,  200L, "Medium"},
            {3500.0, 2048,  350L, "Large"},
            {800.0,   512,  100L, "Small"},
            {2000.0,  768,  200L, "Medium"},
            {5000.0, 2048,  400L, "Large"},
            {1000.0,  512,  100L, "Small"},
            {3000.0, 1536,  300L, "Medium"},
            {4500.0, 2048,  450L, "Large"},
            {1500.0,  768,  150L, "Small"},
            {2500.0, 1024,  250L, "Medium"},
            {5000.0, 2048,  400L, "Large"},
            {1000.0,  512,  100L, "Small"},
            {2000.0, 1024,  200L, "Medium"},
            {4000.0, 2048,  400L, "Large"},
            {1200.0,  512,  120L, "Small"},
        };

        for (int i = 0; i < NUM_VMS && i < vmSpecs.length; i++) {
            vms.add(new CustomVm(
                i,
                (double)  vmSpecs[i][0],
                (int)     vmSpecs[i][1],
                (long)    vmSpecs[i][2],
                10_000L,                   // 10 GB disk (same for all)
                (String)  vmSpecs[i][3]
            ));
        }
        return vms;
    }

    /**
     * Creates a fresh copy of the VM list so each algorithm starts
     * with identical, unplaced VMs.
     */
    private static List<CustomVm> cloneVms(List<CustomVm> template) {
        List<CustomVm> copy = new ArrayList<>();
        for (CustomVm v : template) {
            copy.add(new CustomVm(v.getId(), v.getMips(), v.getRam(),
                v.getBw(), v.getSize(), v.getVmType()));
        }
        return copy;
    }

    // ── Output Helpers ────────────────────────────────────────────────────────

    private static void printBanner() {
        System.out.println();
        System.out.println("+==============================================================+");
        System.out.println("|      VM CONSOLIDATION ALGORITHM COMPARISON SIMULATION        |");
        System.out.println("|  Algorithms : FFD  |  BFD  |  Dynamic Threshold             |");
        System.out.println("|  Hosts      : 10   |  VMs  : 25                             |");
        System.out.println("+==============================================================+");
    }

    private static void printWorkloadSummary(List<CustomVm> vms) {
        long small  = vms.stream().filter(v -> v.getVmType().equals("Small")).count();
        long medium = vms.stream().filter(v -> v.getVmType().equals("Medium")).count();
        long large  = vms.stream().filter(v -> v.getVmType().equals("Large")).count();
        double totalMips = vms.stream().mapToDouble(CustomVm::getMips).sum();

        System.out.println("\n  Data-Centre Configuration");
        System.out.println("  ─────────────────────────");
        System.out.printf("  Hosts   : %d (heterogeneous, 8000–12000 MIPS each)%n", NUM_HOSTS);
        System.out.printf("  VMs     : %d total  (Small=%d, Medium=%d, Large=%d)%n",
            vms.size(), small, medium, large);
        System.out.printf("  Total VM MIPS demand : %.0f MIPS%n", totalMips);
        System.out.printf("  Total Host MIPS      : %.0f MIPS%n",
            java.util.Arrays.stream(HOST_MIPS).sum());
        System.out.println("  SLA Threshold : 90% CPU utilization");
        System.out.println("  Power Model   : P = P_idle + (P_max - P_idle) x u  [linear]");
        System.out.println("                  P_idle = 100 W,  P_max = 200 W per host");
    }

    private static void printComparisonTable(MetricsCalculator... metrics) {
        System.out.println("\n+====================================================================================+");
        System.out.println("|                        ALGORITHM COMPARISON SUMMARY                               |");
        System.out.println("+===============================+========+==========+============+=====+==========+");
        System.out.println("|  Algorithm                    | Hosts  | Avg CPU  | Energy(Wh) |Migr.| SLA Viol |");
        System.out.println("+===============================+========+==========+============+=====+==========+");
        for (MetricsCalculator m : metrics) {
            System.out.printf("|  %-29s|  %3d   |  %5.1f%%  |  %8.2f  | %3d |    %3d   |%n",
                m.getSummaryLine().split("\\|")[0].trim(),
                m.getHostsUsed(),
                m.getAverageCpuUtilization() * 100,
                m.getTotalEnergy(),
                extractMigrations(m.getSummaryLine()),
                m.getSlaViolations());
        }
        System.out.println("+===============================+========+==========+============+=====+==========+");
        System.out.println("\n  Legend:");
        System.out.println("    Hosts    = Active hosts with >=1 VM");
        System.out.println("    Avg CPU  = Mean CPU utilization across active hosts");
        System.out.println("    Energy   = Total Watt-hours consumed (all active hosts)");
        System.out.println("    Migr.    = Number of VM live-migrations performed");
        System.out.println("    SLA Viol = Hosts exceeding 90% CPU utilization");
        System.out.println();
    }

    /** Parses migration count from the summary line string. */
    private static int extractMigrations(String summaryLine) {
        try {
            String part = summaryLine.split("Migrations=")[1].split("\\|")[0].trim();
            return Integer.parseInt(part.trim());
        } catch (Exception e) {
            return 0;
        }
    }
}
