package Auctions;

import java.io.*;
import java.util.*;
import java.net.*;

/**
 * Represents an Agent that interacts with a bank and auction houses.
 * Agents can register with a bank, interact with auction houses,
 * place bids, and manage balances/funds.
 */

public class Agent {
    private static String bankHost;
    private static int bankPort;
    private static String agentName;
    private static double initialBalance;
    private static Map<String, String> auctionHouses = new HashMap<>();

    /**
     * Main entry point for the Agent.
     *
     * @param args command-line args: <name> <initialBalance> <bankHost> <bankPort>
     * @throws IOException
     */
    public static void main(String[] args) throws IOException {
        if(args.length != 4){
            System.out.println("USAGE: java Agent.java " +
                               "<name> <initialBalance> <bankHost> <bankPort>");
        } else {
            agentName = args[0];
            initialBalance = Double.parseDouble(args[1]);
            bankHost = args[2];
            bankPort = Integer.parseInt(args[3]);
        }

        registerWithBank();

        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("Enter the Auction House host:");
            String auctionHost = scanner.nextLine();
            System.out.println("Enter the Auction House port:");
            int auctionPort = scanner.nextInt();

            interactWithAuctionHouse(auctionHost, auctionPort);
        } finally {
            deregisterWithBank();
        }
    }

    /**
     * Handles the interaction with a specified auction house.
     *
     * @param auctionHost hostname of the auction house.
     * @param auctionPort port of the auction house.
     */
    private static void interactWithAuctionHouse(String auctionHost, int auctionPort) {

        // Validate connection first. Should validate for hostnames & IP address.
        NetworkUtils.ConnectionResult result = NetworkUtils.validateConnection
                                                    (auctionHost, auctionPort);
        if (!result.success) {
            System.err.println("Connection Error: " + result.message);
            return;
        }
        System.out.println("Successfully validated connection to auction house at: "
                + auctionHost + " (" + result.resolvedAddress + ")");

        try (Socket socket = new Socket(auctionHost, auctionPort);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             Scanner scanner = new Scanner(System.in)) {

            out.println("REGISTER " + agentName);

            System.out.println("Connected to Auction House at " + auctionHost + ":" + auctionPort);
            System.out.println("Available Commands:");
            System.out.println("  GET_ITEMS - Fetch the list of items for auction.");
            System.out.println("  PLACE_BID <itemId> <bidAmount> - Place a bid on an item.");
            System.out.println("  GET_BALANCE - Check your current account balance.");
            System.out.println("  QUIT - Exit the auction house connection.");

            while (true) {
                System.out.print("> ");
                String command = scanner.nextLine().trim();

                if (command.equalsIgnoreCase("GET_ITEMS") ||
                        command.equalsIgnoreCase("QUIT")){
                    out.println(command);
                } else if (command.startsWith("PLACE_BID")) {
                    String[] parts = command.split(" ");
                    if (parts.length != 3) {
                        System.out.println("ERROR: Invalid PLACE_BID command. Usage: PLACE_BID <itemId> <bidAmount>");
                        continue;
                    }
                    try {
                        Integer.parseInt(parts[1]);
                        Double.parseDouble(parts[2]);
                        out.println(command);
                    } catch (NumberFormatException e) {
                        System.out.println("ERROR: Item ID and bid amount must be numbers.");
                        continue;
                    }
                } else if (command.equalsIgnoreCase("GET_BALANCE")) {
                    String balance = getBalanceFromBank();
                    System.out.println(balance);
                } else {
                    System.out.println("ERROR: Unknown command. Please try again.");
                }

                String response = in.readLine();
                if (response != null) {
                    if (response.equals("GET_ITEMS")) {
                        while ((response = in.readLine()) != null) {
                            if (response.equals("END")) break;
                            System.out.println(response);
                        }
                    } else if (response.equals("BID_ACCEPTED")) {
                        System.out.println("Bid accepted!");
                        out.println("GET_ITEMS");
                        response = in.readLine();
                        while ((response = in.readLine()) != null) {
                            if (response.equals("END")) break;
                            System.out.println(response);
                        }
                    } else if (response.startsWith("WINNER")) {
                        handleWinnerNotification(response, auctionHost);
                    } else {
                        System.out.println(response);
                    }
                }

                if (command.equalsIgnoreCase("QUIT")) {
                    System.out.println("Disconnected from the Auction House.");
                    break;
                }
            }
        } catch (IOException e) {
            System.err.println("ERROR: Could not connect to the Auction House. " + e.getMessage());
        }
    }

    /**
     * Handles notifications of winning an auction.
     *
     * @param response response string from the auction house.
     * @param auctionHost hostname of the auction house.
     */
    private static void handleWinnerNotification(String response, String auctionHost) {
        System.out.println("You won the auction!");
        String[] parts = response.split(" ");
        if (parts.length == 2) {
            try {
                double amount = Double.parseDouble(parts[1]);
                transferFunds(auctionHost, amount);
            } catch (NumberFormatException e) {
                System.err.println("ERROR: Invalid amount in WINNER response: " + response);
            }
        } else {
            System.err.println("ERROR: Malformed WINNER response: " + response);
        }
    }

    /**
     * Registers the Agent with the bank and retrieves the list of available auction houses.
     *
     * @throws IOException
     */
    private static void registerWithBank() throws IOException {
        try (Socket socket = new Socket(bankHost, bankPort);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            out.println("REGISTER_AGENT " + agentName + " " + initialBalance);

            out.println("GET_AUCTION_HOUSES");
            StringBuilder responseBuilder = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) {
                if ("END".equals(line.trim())) break;
                responseBuilder.append(line).append('\n');
            }

            String auctionHousesList = responseBuilder.toString().trim();
            System.out.println("Available Auction Houses:");
            System.out.println(auctionHousesList);
            parseAuctionHouses(auctionHousesList);
        }
    }

    /**
     * Parses a list of auction houses into a map.
     *
     * @param response response string containing auction house details.
     */
    private static void parseAuctionHouses(String response) {
        auctionHouses.clear();
        String[] lines = response.split("\n");
        for (String line : lines) {
            String[] parts = line.split(" -> ");
            if (parts.length == 2) {
                auctionHouses.put(parts[0].trim(), parts[1].trim());
            }
        }
    }

    /**
     * Retrieves the Agent's current balance from the bank.
     *
     * @return string representation of the Agent's balance or an error message.
     */
    private static String getBalanceFromBank() {
        try (Socket socket = new Socket(bankHost, bankPort);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            out.println("GET_BALANCE " + agentName);
            return in.readLine();
        } catch (IOException e) {
            return "ERROR: Unable to retrieve balance. " + e.getMessage();
        }
    }

    /**
     * Transfers funds to an auction house after winning an auction.
     *
     * @param auctionHost hostname of the auction house.
     * @param amount amount to transfer.
     */
    private static void transferFunds(String auctionHost, double amount) {
        try (Socket socket = new Socket(bankHost, bankPort);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println("TRANSFER_FUNDS " + agentName + " " + auctionHost + " " + amount);
            System.out.println("Transferred " + amount + " to " + auctionHost);
        } catch (IOException e) {
            System.err.println("Failed to transfer funds: " + e.getMessage());
        }
    }

    /**
     * Deregisters the Agent from the bank at the end of the session.
     */
    private static void deregisterWithBank() {
        try (Socket socket = new Socket(bankHost, bankPort);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println("DEREGISTER_AGENT " + agentName);
            System.out.println("Agent " + agentName + " deregistered with the bank.");
        } catch (IOException e) {
            System.err.println("Unsuccessful deregistering with bank: " + e.getMessage());
        }
    }
}
