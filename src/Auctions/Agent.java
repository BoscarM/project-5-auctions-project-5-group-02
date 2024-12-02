package Auctions;

import java.io.*;
import java.util.*;
import java.net.*;

public class Agent {
    private static String bankHost = "localhost";
    private static int bankPort = 5678;
    private static String agentName;
    private static double initialBalance;
    private static boolean activelyBidding = false;
    private static Map<String, String> auctionHouses = new HashMap<>();

    public static void main(String[] args) throws IOException {
        agentName = args[0];
        initialBalance = Double.parseDouble(args[1]);
        //Bank Registry
        registerWithBank();

        //get auction houses
        String auctionHouses = getAuctionHouses();
        System.out.println( "Auction Houses:\n" + auctionHouses);

        //Connect to Auction Houses
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("Enter the Auction House host:");
            String auctionHost = scanner.nextLine();
            System.out.println("Enter the Auction House port:");
            int auctionPort = scanner.nextInt();

            try(Socket socket = new Socket(auctionHost, auctionPort);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true)){

                System.out.println("Connected to " + auctionHost + ":" + auctionPort + "\n");
                System.out.println("Enter Commands ie. GET_ITEMS or  PLACE_BID <itemId> <bidAmount> ");

                while (true){
                    String command = scanner.nextLine();
                    out.println(command);
                    String response = in.readLine();

                    while ((response = in.readLine()) != null) {
                        switch (response) {
                            case "ACCEPTED" -> System.out.println("Bid accepted!");
                            case "REJECTED" -> System.out.println("Bid rejected.");
                            case "OUTBID" -> System.out.println("You have been outbid by another bidder.");
                            case "WINNER" -> {
                                System.out.println("You won the auction!");
                                double amount = 0; // Get winning bid amount
                                transferFunds(auctionHost, amount);
                            }
                            default -> System.out.println("INVALID RESPONSE: " + response);
                        }
                    }
                }
            }

        }
    }

    private static void registerWithBank() throws IOException {
        System.out.println("Connecting to the bank at " + bankHost + ":" + bankPort);
        try (Socket socket = new Socket(bankHost, bankPort);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println("REGISTER_AGENT " + agentName + " " + initialBalance);
            System.out.println("Agent registered successfully with the bank.");
        } catch (IOException e) {
            System.err.println("Failed to connect to the bank: " + e.getMessage());
            throw e;
        }
    }

    private static void deregisterWithBank() {
        try (Socket socket = new Socket(bankHost, bankPort);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println("DEREGISTER_AGENT " + agentName);
            System.out.println("Agent " + agentName + " deregistered with the bank.");
        } catch (IOException e) {
            System.err.println("Unsuccessful deregistering with bank: " + e.getMessage());
        }
    }

    private static String getAuctionHouses() throws IOException {
        try (Socket socket = new Socket(bankHost, bankPort);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println("GET_AUCTION_HOUSES");
            String response = in.readLine();
            parseAuctionHouses(response);
            return response;
        }
    }

    private static void transferFunds(String name, double amount) {
        try (Socket socket = new Socket(bankHost, bankPort);
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {
            out.println("TRANSFER_FUNDS " + agentName + " " + name + " " + amount);
            System.out.println("Transferred " + amount + " to " + name);
        } catch (IOException e) {
            System.err.println("Failed to transfer funds: " + e.getMessage());
        }
    }

    public void setActivelyBidding(boolean isActive) {
        activelyBidding = isActive;
    }

    private static void waitForSafeExit() {
        while (activelyBidding) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        System.out.println("No active bids. Safe to exit");
    }

    private static void parseAuctionHouses(String ahList) {
        String[] lines = ahList.split("\n");

        for (String line : lines) {
            String[] parts = line.split(" -> ");
            if (parts.length == 2) {
                auctionHouses.put(parts[0], parts[1]);
            }
        }
    }

    private static String getAuctionHouseAddress(String name) {
        return auctionHouses.getOrDefault(name, "Unknown");
    }
}
