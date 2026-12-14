package com.busbook;

import java.util.*;
import com.busbook.exception.DatabaseException;
import com.busbook.model.Bus;
import com.busbook.repo.*;
import com.busbook.service.*;
import com.busbook.web.*;
import com.sun.net.httpserver.HttpServer;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        Database db = new Database();
        try {
            db.initSchema(Paths.get("db", "schema.sql"));                 // create tables if missing
            BusRepository busRepo = new JdbcBusRepository(db);
            Set<String> have = new HashSet<>();
            for (Bus b : busRepo.findAll()) have.add(b.getId());
            int added = 0;
            for (Bus b : SeedData.buses()) if (have.add(b.getId())) { busRepo.save(b); added++; }   // adds any demo bus that is missing
            if (added > 0) System.out.println("  Added " + added + " demo buses.");

            Map<String, String> types = new HashMap<>();
            for (Bus b : busRepo.findAll()) types.put(b.getId(), b.getType());
            for (Bus b : SeedData.buses())       // long routes stored before the sleeper-only rule
                if (b.getType().equals("Sleeper") && !"Sleeper".equals(types.get(b.getId())) && !busRepo.convertToSleeper(b))
                    System.out.println("  " + b.getName() + " has upcoming tickets, so it stays as it is. Cancel them and restart to make it a sleeper.");

            BookingRepository bookingRepo = new JdbcBookingRepository(db, busRepo);
            BusService buses = new BusService(busRepo, bookingRepo);
            AuthService auth = new AuthService(new JdbcUserRepository(db), new JdbcPasswordResetRepository(db), new ConsoleMailer());
            BookingService bookings = new BookingService(bookingRepo, buses);

            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/api", new ApiHandler(auth, buses, bookings));
            server.createContext("/", new StaticHandler(Paths.get("web")));
            server.setExecutor(Executors.newFixedThreadPool(16));
            server.start();
            System.out.println("\n  MySQL : " + db.describe() + "\n  NeonBus is live -> http://localhost:" + port + "\n");
        } catch (DatabaseException e) {
            System.err.println("\n  Could not use MySQL at " + db.describe());
            System.err.println("  Reason: " + (e.getCause() != null ? e.getCause().getMessage() : e.getMessage()));
            System.err.println("  Check: MySQL is running, DB_USER / DB_PASS are right, and lib/ holds the MySQL connector jar.\n");
            System.exit(1);
        } catch (BindException e) {
            System.err.println("Port " + port + " is already in use. Try another: ./run.sh 9090");
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Could not start: " + e.getMessage());
            System.exit(1);
        }
    }
}
