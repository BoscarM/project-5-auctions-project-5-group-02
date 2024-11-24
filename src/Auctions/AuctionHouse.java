package Auctions;

import java.io.*;
import java.nio.Buffer;
import java.util.*;
import java.net.*;

public class AuctionHouse {
    private final List<Item> items;
    private final String name;
    private final int port;
    private final String bankHost;
    private final int bankPort;
    private boolean activelyBidding = false;

    public  AuctionHouse (String name, int port, String bankHost, int bankPort) {
        this.name = name;
        this.port = port;
        this.bankHost = bankHost;
        this.bankPort = bankPort;
        this.items = new ArrayList<Item>();
        initItems();
    }

    // Initialize items for auction house
    private void initItems() {
        try (BufferedReader reader = new BufferedReader(new FileReader("items.txt"))) {
            String line;

            while ((line = reader.readLine()) != null) {
                String[] itemList = line.split(",");
                int itemID = Integer.parseInt(itemList[0]);
                String itemDescription = itemList[1];
                double minBid = Double.parseDouble(itemList[2]);
                items.add(new Item(itemID, itemDescription, minBid));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    //Start the Server and Handle Agent Connections
    private void startServer() throws IOException {
        ServerSocket serverSocket = new ServerSocket(port);
        System.out.println("Auction House " + name + " on port " + port);
        registerWithBank();

        while(true){
            Socket clientSocket = serverSocket.accept();
            new Thread(new auctionHandler(clientSocket, this)).start();
        }
    }

    private void registerWithBank() {
        //Try Statement Inits the Input/Output Streams
        try(Socket socket = new Socket(bankHost, bankPort);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true)){

            out.println("REGISTER_AUCTION_HOUSE " + name + ' ' + port);
            System.out.println("REGISTER_AUCTION_HOUSE " + name + ' ' + port);

            // Logging
            System.out.println("[LOG] Auction house " + name + " registered with the bank.");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // Deregister
    private void deregisterWithBank() {
        try (Socket socket = new Socket(bankHost, bankPort);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {
            out.println("DEREGISTER_AUCTION_HOUSE " + name);
            System.out.println("Auction house " + name + " deregistered with bank.");
        } catch (IOException e) {
            System.err.println("Unsuccessful deregistering of auction house with the bank: " + e.getMessage());
        }
    }

    public synchronized String getItems(){
        StringBuilder sb = new StringBuilder();
        for (Item item: items) {
            sb.append(item).append("\n");
        }
        return sb.toString();
    }

    // Notify if someone has been outbid
    private void outbidNotification(String agentName, int itemID) {
        System.out.println("Notifying " + agentName + " of being outbid on item " + itemID);
        // ADD LOGIC FOR COMMUNICATING THE MESSAGE.
    }

    public synchronized String placeBid(int itemID, double bid, String agentName){
        for (Item item: items) {
            if (item.getId() == itemID) {

                if (bid < item.getMinimumBid()) {
                    return "ERROR: Bid is below the minimum bid";
                }
                if (bid <= item.getCurrentBid()) {
                    return "ERROR: Bid must be higher than the current bid.";
                }

                try (Socket bankSocket = new Socket(bankHost, bankPort);
                     PrintWriter out = new PrintWriter(bankSocket.getOutputStream(), true);
                     BufferedReader in = new BufferedReader(new InputStreamReader(bankSocket.getInputStream()))) {

                    out.println("BLOCK FUNDS " + agentName + " " + bid);
                    String bankResponse = in.readLine();

                    if (!bankResponse.startsWith("Funds blocked")) {
                        return "ERROR: Unable to block funds. " + bankResponse;
                    }

                } catch (IOException e) {
                    e.printStackTrace();
                    return "ERROR: Could not contact bank to block funds.";
                }

                String previousBidder = item.getHighestBidder();
                item.setCurrentBid(bid, agentName);

                // Logging
                System.out.println("[LOG] Bid of " + bid + " placed by " + agentName + " on item " + itemID);

                if (previousBidder != null) {
                    outbidNotification(previousBidder, itemID);
                }

                new Thread(() -> {
                    try {
                        Thread.sleep(30000); // Wait 30 sec
                        synchronized (this) {
                            if (item.getHighestBidder().equals(agentName)) {
                                items.remove(item);

                                // Logging
                                System.out.println("[LOG] Item " + itemID + " sold to " + agentName);

                                transferFunds(agentName, bid);
                            }
                        }
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }).start();
                return "BID_ACCEPTED";
            }
        }
        //Item Not Found
        return "BID_REJECTED";
    }

    public synchronized void setActivelyBidding(boolean isActive) {
        this.activelyBidding = isActive;
    }

    private void waitForSafeExit() {
        while (activelyBidding) {
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }

        System.out.println("No active bids. Safe to exit.");
    }

    private void transferFunds (String agentName, double amount){
        try(Socket bankSocket = new Socket(bankHost, bankPort);
        PrintWriter out = new PrintWriter(bankSocket.getOutputStream(), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(bankSocket.getInputStream()))){

            // Tell bank to transfer funds from agent to auction house
            out.println("TRANSFER_FUNDS " + agentName + " " + name + " " + amount);
            String bankResponse = in.readLine();
            System.out.println("[LOG] Bank response = " + bankResponse);

        } catch (IOException e){
            e.printStackTrace();
            System.err.println("ERROR: Could not transfer funds for completed auction.");
        }
    }

    public static void main(String[] args) {
        if (args.length < 4) {
            System.out.println("USAGE: java AuctionHouse <name> <port> <bankHost> <bankPort>");
            return;
        }

        String name = args[0];
        int port = Integer.parseInt(args[1]);
        String bankHost = args[2];
        int bankPort = Integer.parseInt(args[3]);

        try {
            AuctionHouse auctionHouse = new AuctionHouse(name, port, bankHost, bankPort);
            auctionHouse.startServer();
        }catch (IOException e){
            System.err.println("Failed to start Auction House: " + e.getMessage());
        }
    }

    /*Inner Class for Handling Agents Connections*/
    private static class auctionHandler implements Runnable {
        private final Socket socket;
        private final AuctionHouse auctionHouse;

        public auctionHandler(Socket socket, AuctionHouse auctionHouse) {
            this.socket = socket;
            this.auctionHouse = auctionHouse;
        }


        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true)){

                String request;
                while ((request = in.readLine()) != null) {
                    String[] actions = request.split(" ");
                    String command = actions[0];
                    String response = "";

                    switch (command) {
                        case "GET_ITEMS" -> {
                            response = auctionHouse.getItems();
                        }
                        case "PLACE_BID" -> {
                            if (actions.length < 3) {
                                response = "ERROR: Invalid PLACE_BID command. Usage: PLACE_BID <itemId> <bidAmount>";
                            } else {
                                int itemID = Integer.parseInt(actions[1]);
                                double bidAmount = Double.parseDouble(actions[2]);
                                String agentName = socket.getInetAddress().getHostName();
                                response = auctionHouse.placeBid(itemID, bidAmount, agentName);
                            }
                        }
                        case "QUIT" -> {
                            response = "Disconnecting from the Auction House. Goodbye.";
                            break;
                        }
                        default -> {
                            response = "ERROR: Unknown Command";
                        }
                    }
                    out.println(response);
                    if (command.equals("QUIT")) break;
                }

            } catch (IOException e){
                e.printStackTrace();
            }
        }
    }


    /*Inner Class for Recording Items*/
    class Item {
        private final int id;
        private final String description;
        private final double minimumBid;
        private double currentBid;
        private String highestBidder;
        public Item(int id, String description, double minimumBid) {
            this.id = id;
            this.description = description;
            this.minimumBid = minimumBid;
            this.currentBid = 0;
            this.highestBidder = null;
        }
        public int getId() {return id;}
        public double getCurrentBid() {return currentBid;}
        public double getMinimumBid() {return minimumBid;}

        public void setCurrentBid(double currentBid, String highestBidder) {
            this.currentBid = currentBid;
            this.highestBidder = highestBidder;
        }

        public String getHighestBidder() {
            return highestBidder == null ? "No Bidder" : highestBidder;
        }

        @Override
        public String toString() {
            return "Item ID: " + id + ", Description: " + description + ", Minimum Bid: " + minimumBid +
                ", Current Bid: " + currentBid + " by " + (highestBidder == null ? "No Bidder" : highestBidder);
        }
    }
}