package Auctions;

import java.io.*;
import java.net.*;
import java.util.*;

public class AutoBidderAgent {
    private static String bankHost = "localhost";
    private static int bankPort = 5678;
    private static String agentName = "AutoBidder";
    private static double initialBalance = 500.0; // hardcoded
    private static boolean activelyBidding = true;

    public static void main(String[] args) {
        try {
            registerWithBank();
            String auctionHouses = getAuctionHouses();
            System.out.println("Auction Houses:\n" + auctionHouses);
            // parse auction house list
            Map<String, String> auctionHouseMap = parseAuctionHouses(auctionHouses);
            // bid randomly until no more money
            for (Map.Entry<String, String> entry : auctionHouseMap.entrySet()) {
                String host = entry.getKey();
                int port = Integer.parseInt(entry.getValue().split(":")[1]);

                // connect to the auction house, place bids
                try (Socket socket = new Socket(host, port);
                     BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                     PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

                    System.out.println("Connected to Auction House: " + host + ":" + port);

                    // Add these two lines here
                    out.println("REGISTER " + agentName);
                    System.out.println("Sent registration to auction house: " + agentName);

                    out.println("GET_ITEMS");
                    String items = in.readLine();
                    System.out.println("Available Items:\n" + items);

                    String[] itemList = items.split("\n");
                    for (String item : itemList) {
                        if (item.trim().isEmpty()) continue;

                        // extract item details (formatting??)
                        String[] details = item.split(",");
                        int itemId = Integer.parseInt(details[0].split(":")[1].trim());
                        double minBid = Double.parseDouble(details[2].split(":")[1].trim());

                        // random bid above minimum
                        double randomBid = minBid + Math.random() * 10;
                        out.println("PLACE_BID " + itemId + " " + randomBid);
                        String response = in.readLine();
                        System.out.println("Bid Response: " + response);

                        // handle auction house response
                        if (response.equals("BID_ACCEPTED")) {
                            System.out.println("Bid accepted for item " + itemId + " with bid " + randomBid);
                        } else if (response.startsWith("ERROR")) {
                            System.out.println("Bid rejected: " + response);
                        }
                    }
                } catch (IOException e) {
                    System.err.println("Failed to connect to auction house: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }

    private static void registerWithBank() throws IOException {
        try (Socket socket = new Socket(bankHost, bankPort);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println("CREATE_ACCOUNT " + agentName + " " + initialBalance);
            System.out.println("Registered AutoBidderAgent with the bank.");
        }
    }

    private static String getAuctionHouses() throws IOException {
        try (Socket socket = new Socket(bankHost, bankPort);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            out.println("GET_AUCTION_HOUSES");
            return in.readLine();
        }
    }

    private static Map<String, String> parseAuctionHouses(String auctionHouses) {
        Map<String, String> auctionHouseMap = new HashMap<>();
        String[] lines = auctionHouses.split("\n");

        for (String line : lines) {
            String[] parts = line.split(" -> ");
            if (parts.length == 2) {
                auctionHouseMap.put(parts[0].trim(), parts[1].trim());
            }
        }
        return auctionHouseMap;
    }
}
