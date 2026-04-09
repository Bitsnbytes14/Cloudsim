package main.algorithms;

import main.models.CustomHost;
import main.models.CustomVm;
import main.utils.MetricsCalculator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * ============================================================
 *  First Fit Decreasing (FFD) VM Placement Algorithm
 * ============================================================
 *
 * STRATEGY:
 *   1. Sort all VMs by CPU demand in DESCENDING order
 *      (largest VMs are placed first — reduces fragmentation).
 *   2. For each VM, scan hosts from Host-0 onward.
 *   3. Place the VM on the FIRST host that has enough resources.
 *   4. If no host fits, the VM is left unplaced.
 *
 * ADVANTAGE: Simple, fast, good bin-packing approximation.
 * DISADVANTAGE: May leave large gaps on later hosts.
 */
public class FFDAllocator {

    private final List<CustomHost> hosts;
    private final List<CustomVm>   vms;

    public FFDAllocator(List<CustomHost> hosts, List<CustomVm> vms) {
        this.hosts = hosts;
        this.vms   = vms;
    }

    /**
     * Executes the FFD placement and returns a MetricsCalculator
     * populated with the results of this run.
     */
    public MetricsCalculator run() {
        System.out.println("\n  [FFD] Sorting VMs by CPU (descending)...");

        // Step 1 – Sort VMs by MIPS descending
        List<CustomVm> sortedVms = new ArrayList<>(vms);
        sortedVms.sort(Comparator.comparingDouble(CustomVm::getMips).reversed());

        int placed     = 0;
        int unplaced   = 0;
        int migrations = 0;   // FFD is a static placement — no migrations

        // Step 2 & 3 – First-fit scan for each VM
        for (CustomVm vm : sortedVms) {
            boolean allocated = false;

            for (CustomHost host : hosts) {
                if (host.allocateVm(vm)) {
                    vm.setHostId(host.getId());
                    allocated = true;
                    placed++;
                    System.out.printf("  [FFD] VM[%2d|%-6s] %.0f MIPS → Host[%2d] "
                            + "(CPU now %.1f%%)%n",
                        vm.getId(), vm.getVmType(), vm.getMips(),
                        host.getId(), host.getCpuUtilization() * 100);
                    break;
                }
            }

            if (!allocated) {
                unplaced++;
                System.out.printf("  [FFD] VM[%2d|%-6s] %.0f MIPS → UNPLACED (no host fits)%n",
                    vm.getId(), vm.getVmType(), vm.getMips());
            }
        }

        System.out.printf("  [FFD] Done — %d placed, %d unplaced.%n%n", placed, unplaced);

        return new MetricsCalculator("First Fit Decreasing (FFD)", hosts, vms, migrations);
    }
}
