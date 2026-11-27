package com.bank.server;

import java.io.IOException;
import java.net.BindException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Task 1: TCP server using ServerSocket.
 * Start this first. It waits for clients and gives each one its own thread (ClientHandler).
 */
public class BankServer {

    public static final int PORT = 5000;

    public static void main(String[] args) {
        BankDAO dao = new BankDAO();

        // Check the database BEFORE accepting customers
        try {
            dao.checkConnection();
            System.out.println("[server] Connected to MySQL database successfully.");
        } catch (SQLException e) {
            System.err.println("[server] Cannot connect to the database: " + e.getMessage());
            System.err.println("[server] Check: 1) MySQL is running, 2) USER/PASSWORD in "
                    + "DBConnection.java, 3) the connector jar is inside the 'lib' folder, "
                    + "4) you ran sql\\schema.sql");
            return;
        }

        ExecutorService pool = Executors.newFixedThreadPool(10);   // up to 10 clients at once

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("[server] Bank server listening on port " + PORT
                    + "  (press Ctrl+C to stop)");

            while (true) {
                Socket client = serverSocket.accept();              // waits here for a client
                pool.execute(new ClientHandler(client, dao));
            }

        } catch (BindException e) {
            System.err.println("[server] Port " + PORT + " is already in use. "
                    + "Close the other server window and try again.");
        } catch (IOException e) {
            System.err.println("[server] Server error: " + e.getMessage());
        } finally {
            pool.shutdown();
        }
    }
}
