package ir.ac.kharazmi;

import java.util.Scanner;
import ir.ac.kharazmi.ds.parkSimulator.ParkSimulator;
import ir.ac.kharazmi.ds.ride.Ride;

/**
 * Main — entry point for the theme-park simulator.
 *
 * Sets up rides, then feeds commands line-by-line from stdin
 * until EOF. Each line is forwarded to ParkSimulator.processCommand().
 *
 * Default rides (matching the course test scenarios):
 *   Jet   : capacity 2, duration  5 min
 *   Wheel : capacity 3, duration 10 min
 */
public class Main {

    public static void main(String[] args) {

        ParkSimulator sim = new ParkSimulator();
        sim.addRide(new Ride("Jet",   2,  5));
        sim.addRide(new Ride("Wheel", 3, 10));

        Scanner sc = new Scanner(System.in);
        while (sc.hasNextLine()) {
            String line = sc.nextLine();
            if (line == null) break;
            sim.processCommand(line.trim());
        }
        sc.close();
    }
}
