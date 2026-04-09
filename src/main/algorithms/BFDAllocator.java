package main.algorithms;

import main.models.CustomHost;
import main.models.CustomVm;
import main.utils.MetricsCalculator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * ============================================================
 *  Best Fit Decreasing (BFD) VM Placement Algorithm
 * ============================================================
 *
 * STRATEGY:
 *   1. Sort all VMs by CPU demand in DESCENDING order.
 *   2. For each VM, evaluate ALL hosts and pick the one
 *      whose remaining CPU capacity is the SMALLEST that
 *      still fits the VM (tightest fit / least slack).
 *   3. This maximises packing density and reduces the
 *      number of active hosts.
 *
 * ADVANTAGE: Better bin utilization than FFD; fewer active hosts.
 * DISADVANTAGE: O(n·m) scan per VM — slower for large fleets.
 */
public class BFDAllocator {

    private final List<CustomHost> hosts;
    private final List<CustomVm>   vms;

    public BFDAllocator(List<CustomHost> hosts, List<CustomVm> vms) {
        this.hosts = hosts;
        this.vms   = vms;
    }

    /**
     * Executes the BFD placement and returns a MetricsCalculator
     * populated with the results of this run.
     */
    public MetricsCalculator run() {
        System.out.println("\n  [BFD] Sorting VMs by CPU (descending)...");

        // Step 1 – Sort VMs by MIPS descending
        List<CustomVm> sortedVms = new ArrayList<>(vms);
        sortedVms.sort(Comparator.comparingDouble(CustomVm::getMips).reversed());

        int placed     = 0;
        int unplaced   = 0;
        int migrations = 0;   // BFD is a static placement — no migrations

        // Step 2 – Best-fit scan for each VM
        for (CustomVm vm : sortedVms) {
            CustomHost bestHost    = null;
            double     leastSlack  = Double.MAX_VALUE;

            for (CustomHost host : hosts) {
                if (host.canHost(vm)) {
                    // Slack = remaining MIPS after placing this VM
                    double slack = host.getFreeMips() - vm.getMips();
                    if (slack < leastSlack) {
                        leastSlack = slack;
                        bestHost   = host;
                    }
                }
            }

            if (bestHost != null) {
                bestHost.allocateVm(vm);
                vm.setHostId(bestHost.getId());
                placed++;
                System.out.printf("  [BFD] VM[%2d|%-6s] %.0f MIPS → Host[%2d] "
                        + "(slack=%.0f MIPS, CPU now %.1f%%)%n",
                    vm.getId(), vm.getVmType(), vm.getMips(),
                    bestHost.getId(), leastSlack,
                    bestHost.getCpuUtilization() * 100);
            } else {
                unplaced++;
                System.out.printf("  [BFD] VM[%2d|%-6s] %.0f MIPS → UNPLACED (no host fits)%n",
                    vm.getId(), vm.getVmType(), vm.getMips());
            }
        }

        System.out.printf("  [BFD] Done — %d placed, %d unplaced.%n%n", placed, unplaced);

        return new MetricsCalculator("Best Fit Decreasing (BFD)", hosts, vms, migrations);
    }
}
