package main.utils;

import main.models.CustomHost;
import java.util.List;

/**
 * PowerModel provides energy-consumption calculations for hosts.
 *
 * Linear Power Model:
 *   P(u) = P_idle + (P_max - P_idle) * u
 *   where u = CPU utilization ∈ [0, 1]
 *
 * Energy over time T (hours):
 *   E = P(u) * T  (in Watt-hours)
 */
public class PowerModel {

    // Simulation time period in hours (represents one scheduling epoch)
    private static final double SIM_HOURS = 1.0;

    /**
     * Computes instantaneous power (Watts) for a single host.
     */
    public static double computePower(CustomHost host) {
        return host.getCurrentPower();
    }

    /**
     * Computes total energy (Watt-hours) consumed by all hosts
     * over the simulation period.
     */
    public static double computeTotalEnergy(List<CustomHost> hosts) {
        double totalEnergy = 0.0;
        for (CustomHost host : hosts) {
            totalEnergy += host.getCurrentPower() * SIM_HOURS;
        }
        return totalEnergy;
    }

    /**
     * Computes average power across all active (non-empty) hosts.
     */
    public static double computeAveragePower(List<CustomHost> hosts) {
        long activeCount = hosts.stream()
            .filter(h -> h.getVmCount() > 0)
            .count();
        if (activeCount == 0) return 0.0;

        double totalPower = hosts.stream()
            .filter(h -> h.getVmCount() > 0)
            .mapToDouble(CustomHost::getCurrentPower)
            .sum();
        return totalPower / activeCount;
    }

    /**
     * Prints a per-host power breakdown table.
     */
    public static void printPowerBreakdown(List<CustomHost> hosts) {
        System.out.println("  +----------+----------------+--------------+--------------+");
        System.out.println("  |  Host ID |  Utilization   |  Power (W)   | Energy (Wh)  |");
        System.out.println("  +----------+----------------+--------------+--------------+");
        for (CustomHost host : hosts) {
            if (host.getVmCount() > 0) {
                System.out.printf("  |  Host %2d |    %6.2f %%    |   %8.2f   |   %8.2f   |%n",
                    host.getId(),
                    host.getCpuUtilization() * 100,
                    host.getCurrentPower(),
                    host.getCurrentPower() * SIM_HOURS);
            }
        }
        System.out.println("  +----------+----------------+--------------+--------------+");
    }
}
