package com.bank.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.sql.SQLException;
import java.util.List;

/**
 * Handles ONE connected customer (each client gets its own thread).
 *
 * Simple text protocol, one command per line:
 *   LOGIN <account_no> <pin>   ->  OK <holder name>   | ERROR <msg> | BYE <msg>
 *   BALANCE                    ->  OK <balance>
 *   DEPOSIT <amount>           ->  OK <new balance>
 *   WITHDRAW <amount>          ->  OK <new balance>
 *   HISTORY                    ->  OK <n>   followed by n lines of text
 *   QUIT                       ->  BYE <msg>
 */
public class ClientHandler implements Runnable {

    private static final int MAX_LOGIN_ATTEMPTS = 3;
    private static final int IDLE_TIMEOUT_MS = 5 * 60 * 1000;          // 5 minutes
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000");

    private final Socket socket;
    private final BankDAO dao;
    private int loggedInAccount = -1;
    private int failedLogins = 0;

    public ClientHandler(Socket socket, BankDAO dao) {
        this.socket = socket;
        this.dao = dao;
    }

    @Override
    public void run() {
        String who = String.valueOf(socket.getRemoteSocketAddress());
        log("Client connected: " + who);

        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true)) {

            socket.setSoTimeout(IDLE_TIMEOUT_MS);

            String line;
            while ((line = in.readLine()) != null) {
                boolean keepGoing = handleCommand(line.trim(), out);
                if (out.checkError()) {                       // PrintWriter hides I/O errors, so check
                    throw new IOException("could not send data to the client");
                }
                if (!keepGoing) {
                    break;
                }
            }
            log("Client disconnected: " + who);

        } catch (SocketTimeoutException e) {
            log("Client idle for too long, closing: " + who);
        } catch (IOException e) {
            log("Network error with " + who + ": " + e.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {
                // ignore
            }
        }
    }

    /** Returns false when the connection should be closed. */
    private boolean handleCommand(String line, PrintWriter out) {
        if (line.isEmpty()) {
            out.println("ERROR Empty command.");
            return true;
        }

        String[] parts = line.split("\\s+");
        String cmd = parts[0].toUpperCase();

        try {
            if ("LOGIN".equals(cmd)) {
                return doLogin(parts, out);
            }
            if ("QUIT".equals(cmd)) {
                out.println("BYE Thank you for banking with us.");
                return false;
            }

            // everything below needs a logged-in customer
            if (loggedInAccount < 0) {
                out.println("ERROR Please log in first.");
                return true;
            }

            switch (cmd) {
                case "BALANCE":
                    out.println("OK " + dao.getBalance(loggedInAccount).toPlainString());
                    break;

                case "DEPOSIT":
                    BigDecimal dep = parseAmount(parts);
                    out.println("OK " + dao.deposit(loggedInAccount, dep).toPlainString());
                    log("Account " + loggedInAccount + " deposited " + dep.toPlainString());
                    break;

                case "WITHDRAW":
                    BigDecimal wd = parseAmount(parts);
                    out.println("OK " + dao.withdraw(loggedInAccount, wd).toPlainString());
                    log("Account " + loggedInAccount + " withdrew " + wd.toPlainString());
                    break;

                case "HISTORY":
                    List<String> rows = dao.getHistory(loggedInAccount);
                    out.println("OK " + rows.size());
                    for (String row : rows) {
                        out.println(row);
                    }
                    break;

                default:
                    out.println("ERROR Unknown command: " + cmd);
            }

        } catch (InvalidTransactionException e) {
            // Task 6: invalid transaction -> tell the customer why
            out.println("ERROR " + e.getMessage());
            log("Rejected (account " + loggedInAccount + "): " + e.getMessage());
        } catch (SQLException e) {
            // Task 6: database failure -> log details on the server, short message to the customer
            log("DATABASE ERROR: " + e.getMessage());
            out.println("ERROR Database problem on the server. Please try again later.");
        }
        return true;
    }

    private boolean doLogin(String[] parts, PrintWriter out) throws SQLException {
        if (parts.length != 3) {
            out.println("ERROR Usage: LOGIN <account_no> <pin>");
            return true;
        }

        int accountNo;
        try {
            accountNo = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            out.println("ERROR Account number must contain digits only.");
            return true;
        }

        String name = dao.login(accountNo, parts[2]);
        if (name == null) {
            failedLogins++;
            if (failedLogins >= MAX_LOGIN_ATTEMPTS) {
                out.println("BYE Too many failed login attempts. Connection closed.");
                log("Too many failed logins, closing connection.");
                return false;
            }
            out.println("ERROR Invalid account number or PIN. Attempts left: "
                    + (MAX_LOGIN_ATTEMPTS - failedLogins));
            return true;
        }

        loggedInAccount = accountNo;
        failedLogins = 0;
        out.println("OK " + name);
        log("Account " + accountNo + " logged in.");
        return true;
    }

    /** Validates the amount typed by the customer. */
    private BigDecimal parseAmount(String[] parts) throws InvalidTransactionException {
        if (parts.length != 2) {
            throw new InvalidTransactionException("Please enter an amount, e.g. 500 or 250.75");
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(parts[1]);
        } catch (NumberFormatException e) {
            throw new InvalidTransactionException("Amount must be a valid number.");
        }
        if (amount.signum() <= 0) {
            throw new InvalidTransactionException("Amount must be greater than zero.");
        }
        if (amount.scale() > 2) {
            throw new InvalidTransactionException("Amount can have at most 2 decimal places.");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new InvalidTransactionException(
                    "Maximum allowed per transaction is " + MAX_AMOUNT.toPlainString());
        }
        return amount;
    }

    private static synchronized void log(String message) {
        System.out.println("[server] " + message);
    }
}
