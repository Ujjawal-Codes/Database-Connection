package com.bank.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Scanner;

/**
 * Task 1 & 2: TCP client using Socket.
 * Lets a customer log in, check balance, deposit, withdraw and see a mini statement.
 */
public class BankClient {

    private static final String HOST = "localhost";
    private static final int PORT = 5000;
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 15000;

    private BufferedReader in;
    private PrintWriter out;

    public static void main(String[] args) {
        new BankClient().start();
    }

    private void start() {
        Scanner sc = new Scanner(System.in);

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(HOST, PORT), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(READ_TIMEOUT_MS);

            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);

            System.out.println("Connected to bank server at " + HOST + ":" + PORT);

            if (login(sc)) {
                menuLoop(sc);
            }

        // ---- Task 6: network failure handling ----
        } catch (ConnectException e) {
            System.err.println("Could not connect to the bank server. "
                    + "Is the server running? (" + e.getMessage() + ")");
        } catch (SocketTimeoutException e) {
            System.err.println("The server did not respond in time: " + e.getMessage());
        } catch (UnknownHostException e) {
            System.err.println("Unknown server address: " + HOST);
        } catch (IOException e) {
            System.err.println("Network problem: " + e.getMessage());
        }

        System.out.println("Client closed.");
    }

    // ------------------------------------------------------------------ login
    private boolean login(Scanner sc) throws IOException {
        System.out.println("\n===== BANK LOGIN =====");
        while (true) {
            System.out.print("Account number: ");
            String acc = sc.nextLine().trim();
            System.out.print("PIN: ");
            String pin = sc.nextLine().trim();

            String resp = send("LOGIN " + acc + " " + pin);

            if (resp.startsWith("OK")) {
                System.out.println("\nWelcome, " + text(resp) + "!");
                return true;
            }
            if (resp.startsWith("BYE")) {
                System.out.println(text(resp));
                return false;
            }
            System.out.println("Error: " + text(resp));
        }
    }

    // ------------------------------------------------------------------- menu
    private void menuLoop(Scanner sc) throws IOException {
        while (true) {
            System.out.println("\n===== MENU =====");
            System.out.println("1. Check balance");
            System.out.println("2. Deposit money");
            System.out.println("3. Withdraw money");
            System.out.println("4. Mini statement (last 10 transactions)");
            System.out.println("5. Exit");
            System.out.print("Choose an option: ");

            String choice = sc.nextLine().trim();

            switch (choice) {
                case "1":
                    show(send("BALANCE"), "Current balance: ");
                    break;
                case "2":
                    System.out.print("Amount to deposit: ");
                    show(send("DEPOSIT " + sc.nextLine().trim()), "Deposit successful. New balance: ");
                    break;
                case "3":
                    System.out.print("Amount to withdraw: ");
                    show(send("WITHDRAW " + sc.nextLine().trim()), "Withdrawal successful. New balance: ");
                    break;
                case "4":
                    showHistory(send("HISTORY"));
                    break;
                case "5":
                    System.out.println(text(send("QUIT")));
                    return;
                default:
                    System.out.println("Invalid choice. Please enter a number from 1 to 5.");
            }
        }
    }

    // ---------------------------------------------------------------- helpers
    /** Sends one command and returns the server's first response line. */
    private String send(String command) throws IOException {
        out.println(command);
        if (out.checkError()) {
            throw new IOException("Lost connection to the server.");
        }
        String response = in.readLine();
        if (response == null) {
            throw new IOException("The server closed the connection (it may have stopped, "
                    + "or your session timed out).");
        }
        return response;
    }

    /** Prints "OK <data>" responses with a label, or the error message. */
    private void show(String response, String okLabel) {
        if (response.startsWith("OK")) {
            System.out.println(okLabel + text(response));
        } else {
            System.out.println("Error: " + text(response));
        }
    }

    private void showHistory(String response) throws IOException {
        if (!response.startsWith("OK")) {
            System.out.println("Error: " + text(response));
            return;
        }
        int count = Integer.parseInt(text(response).trim());
        if (count == 0) {
            System.out.println("No transactions yet.");
            return;
        }
        System.out.println("\nDate/Time           | Type     |       Amount | Balance after");
        System.out.println("---------------------------------------------------------------");
        for (int i = 0; i < count; i++) {
            String row = in.readLine();
            if (row == null) {
                throw new IOException("The server closed the connection while sending history.");
            }
            System.out.println(row);
        }
    }

    /** Removes the first word (OK / ERROR / BYE) from a response line. */
    private static String text(String response) {
        int space = response.indexOf(' ');
        return space < 0 ? "" : response.substring(space + 1);
    }
}
