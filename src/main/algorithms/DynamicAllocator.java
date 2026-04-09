package main.algorithms;

import main.models.CustomHost;
import main.models.CustomVm;
import main.utils.MetricsCalculator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * ============================================================
 *  Dynamic Threshold-Based VM Consolidation Algorithm
 * ============================================================
 *
 * This algorithm combines initial placement with dynamic
 * consolidation using upper/lower CPU utilization thresholds.
 *
 * PHASE 1 — Initial Placement (First-Fit):
 *   Place all VMs using a simple first-fit strategy.
 *
 * PHASE 2 — Consolidation Loop (repeated until stable):
 *   (A) OVERLOADED hosts (CPU > UPPER_THRESHOLD = 80%):
 *       → Migrate the LARGEST VM away to a lighter host.
 *   (B) UNDERLOADED hosts (CPU < LOWER_THRESHOLD = 20%):
 *       → Migrate ALL VMs to other hosts and POWER OFF the host.
 *
 * ADVANTAGE: Energy-aware; adapts to load changes dynamically.
 * DISADVANTAGE: May require many migrations; SLA risk during moves.
 */
public class DynamicAllocator {

    private static final double UPPER_THRESHOLD = 0.80;  // 80% CPU → overloaded
    private static final double LOWER_THRESHOLD = 0.20;  // 20% CPU → underloaded
    private static final int    MAX_ITERATIONS  = 20;    // Safety cap on loop

    private final List<CustomHost> hosts;
    private final List<CustomVm>   vms;
    private int migrationCount = 0;

    // Tracks which VMs are on which host (mutable during consolidation)
    private final List<List<CustomVm>> hostVmMap;

    public DynamicAllocator(List<CustomHost> hosts, List<CustomVm> vms) {
        this.hosts      = hosts;
        this.vms        = vms;
        this.hostVmMap  = new ArrayList<>();
        for (int i = 0; i < hosts.size(); i++) {
            hostVmMap.add(new ArrayList<>());
        }
    }

    /**
     * Runs the full dynamic consolidation algorithm.
     */
    public MetricsCalculator run() {

        // ── Phase 1: Initial First-Fit Placement ─────────────────────────────
        System.out.println("\n  [DYN] Phase 1: Initial First-Fit placement...");
        initialPlacement();

        // ── Phase 2: Dynamic Consolidation ───────────────────────────────────
        System.out.println("  [DYN] Phase 2: Dynamic consolidation...");
        consolidate();

        System.out.printf("  [DYN] Done — Total migrations: %d%n%n", migrationCount);

        return new MetricsCalculator(
            "Dynamic Threshold Consolidation", hosts, vms, migrationCount);
    }

    // ── Phase 1 ──────────────────────────────────────────────────────────────

    /** First-fit placement without any sorting. */
    private void initialPlacement() {
        int placed = 0, unplaced = 0;
        for (CustomVm vm : vms) {
            boolean allocated = false;
            for (int i = 0; i < hosts.size(); i++) {
                CustomHost host = hosts.get(i);
                if (host.isActive() && host.allocateVm(vm)) {
                    vm.setHostId(host.getId());
                    hostVmMap.get(i).add(vm);
                    allocated = true;
                    placed++;
                    System.out.printf("  [DYN]  VM[%2d] → Host[%2d] (CPU=%.1f%%)%n",
                        vm.getId(), host.getId(), host.getCpuUtilization() * 100);
                    break;
                }
            }
            if (!allocated) {
                unplaced++;
                System.out.printf("  [DYN]  VM[%2d] UNPLACED%n", vm.getId());
            }
        }
        System.out.printf("  [DYN] Initial: %d placed, %d unplaced.%n", placed, unplaced);
    }

    // ── Phase 2 ──────────────────────────────────────────────────────────────

    /**
     * Repeatedly scans for overloaded and underloaded hosts
     * and migrates VMs until the system is stable or max iterations reached.
     */
    private void consolidate() {
        for (int iter = 0; iter < MAX_ITERATIONS; iter++) {
            boolean changed = false;

            // --- Handle OVERLOADED hosts first ---
            for (int i = 0; i < hosts.size(); i++) {
                CustomHost host = hosts.get(i);
                if (!host.isActive() || host.getVmCount() == 0) continue;

                if (host.getCpuUtilization() > UPPER_THRESHOLD) {
                    System.out.printf("  [DYN] Iter%2d: Host[%2d] OVERLOADED (%.1f%%)%n",
                        iter, host.getId(), host.getCpuUtilization() * 100);

                    // Migrate the largest VM off this host
                    CustomVm victimVm = getLargestVm(hostVmMap.get(i));
                    if (victimVm != null) {
                        boolean migrated = migrateVm(victimVm, i);
                        if (migrated) changed = true;
                    }
                }
            }

            // --- Handle UNDERLOADED hosts ---
            for (int i = 0; i < hosts.size(); i++) {
                CustomHost host = hosts.get(i);
                if (!host.isActive() || host.getVmCount() == 0) continue;

                if (host.getCpuUtilization() < LOWER_THRESHOLD) {
                    System.out.printf("  [DYN] Iter%2d: Host[%2d] UNDERLOADED (%.1f%%) → consolidating%n",
                        iter, host.getId(), host.getCpuUtilization() * 100);

                    // Migrate ALL VMs from this underloaded host
                    List<CustomVm> vmsToMigrate = new ArrayList<>(hostVmMap.get(i));
                    boolean allMigrated = true;
                    for (CustomVm vm : vmsToMigrate) {
                        boolean migrated = migrateVm(vm, i);
                        if (migrated) changed = true;
                        else allMigrated = false;
                    }

                    // Power off only if all VMs were successfully migrated
                    if (allMigrated && hostVmMap.get(i).isEmpty()) {
                        host.setActive(false);
                        System.out.printf("  [DYN] Iter%2d: Host[%2d] powered OFF (empty)%n",
                            iter, host.getId());
                    }
                }
            }

            if (!changed) {
                System.out.printf("  [DYN] Converged after %d iteration(s).%n", iter + 1);
                break;
            }
        }
    }

    /**
     * Attempts to migrate a VM from sourceHostIndex to any other eligible host.
     * Returns true if the migration succeeded.
     */
    private boolean migrateVm(CustomVm vm, int sourceHostIndex) {
        CustomHost sourceHost = hosts.get(sourceHostIndex);

        // Find best destination: least-slack host that can absorb the VM
        // and is not overloaded after placement
        CustomHost destHost  = null;
        int        destIndex = -1;
        double     leastSlack = Double.MAX_VALUE;

        for (int j = 0; j < hosts.size(); j++) {
            if (j == sourceHostIndex) continue;
            CustomHost candidate = hosts.get(j);
            if (!candidate.isActive()) continue;
            if (!candidate.canHost(vm))   continue;

            // Projected utilization after placing VM
            double projectedUtil = (candidate.getUsedMips() + vm.getMips())
                                   / candidate.getTotalMips();
            if (projectedUtil > UPPER_THRESHOLD) continue;  // Would overload

            double slack = candidate.getFreeMips() - vm.getMips();
            if (slack < leastSlack) {
                leastSlack = slack;
                destHost   = candidate;
                destIndex  = j;
            }
        }

        if (destHost == null) {
            System.out.printf("  [DYN]    VM[%2d] cannot be migrated — no suitable host.%n",
                vm.getId());
            return false;
        }

        // Perform migration
        sourceHost.deallocateVm(vm);
        hostVmMap.get(sourceHostIndex).remove(vm);

        destHost.allocateVm(vm);
        vm.setHostId(destHost.getId());
        vm.setMigrating(true);
        hostVmMap.get(destIndex).add(vm);

        migrationCount++;
        System.out.printf("  [DYN]    VM[%2d|%-6s] migrated Host[%2d]→Host[%2d] "
                + "(dest CPU now %.1f%%)%n",
            vm.getId(), vm.getVmType(),
            sourceHost.getId(), destHost.getId(),
            destHost.getCpuUtilization() * 100);

        return true;
    }

    /** Returns the VM with the highest MIPS demand from the given list. */
    private CustomVm getLargestVm(List<CustomVm> vmList) {
        return vmList.stream()
            .max(Comparator.comparingDouble(CustomVm::getMips))
            .orElse(null);
    }
}
