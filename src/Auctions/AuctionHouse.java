package Auctions;

import java.io.*;
import java.util.*;
import java.net.*;

/**
 * Represents an Auction House that hosts auctions for items.
 * It registers with a bank and interacts with agents for bidding activities.
 */
public class AuctionHouse {
    private final List<Item> items;
    private List<Item> itemsForSale = new ArrayList<>();
    private final String name;
    private final int port;
    private final String bankHost;
    private final int bankPort;
    private boolean activelyBidding = false;

    /**
     * Constructs an AuctionHouse instance.
     *
     * @param name name of the auction house
     * @param port port number the auction house listens on
     * @param bankHost hostname of the bank
     * @param bankPort port number of the bank
     * @param itemsFilePath the file path containing the list of items
     */
    public AuctionHouse(String name, int port, String bankHost, int bankPort, String itemsFilePath) {
        this.name = name;
        this.port = port;
        this.bankHost = bankHost;
        this.bankPort = bankPort;
        this.items = new ArrayList<>();
        initItems(itemsFilePath);
        Collections.shuffle(items);
    }

    /**
     * Initializes the list of items for the auction house from a file.
     *
     * @param filePath the path to the file containing item details
     */
    private void initItems(String filePath) {
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] itemList = line.split("\\|");
                if (itemList.length != 3) {
                    System.err.println("Invalid item format on line: " + line);
                    continue;
                }
                int itemID = Integer.parseInt(itemList[0].trim());
                String itemDescription = itemList[1].trim();
                double minBid = Double.parseDouble(itemList[2].trim());

                items.add(new Item(itemID, itemDescription, minBid));
            }
        } catch (IOException e) {
            System.err.println("Error reading items file: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.err.println("Invalid number format in items file: " + e.getMessage());
        }
    }

    /**
     * Starts the auction house server and handles client connections.
     *
     * @throws IOException
     */
    private void startServer() throws IOException {
        ServerSocket serverSocket = new ServerSocket(port);
        System.out.println("Auction House " + name + " on port " + port);
        registerWithBank();

        while (itemsForSale.size() < 3 && !items.isEmpty()) {
            itemsForSale.add(items.remove(0));
        }

        while (true) {
            Socket clientSocket = serverSocket.accept();
            new Thread(new auctionHandler(clientSocket, this)).start();
        }
    }

    /**
     * Registers the auction house with the bank.
     */
    private void registerWithBank() {
        try {
            Socket socket = new Socket(bankHost, bankPort);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

            String host = NetworkUtils.getHostAddress();
            out.println("REGISTER_AUCTION_HOUSE " + name + " " + host + " " + port);
            System.out.println("[LOG] Registered Auction House: " + name);
        } catch (IOException e) {
            System.err.println("Cannot register with bank: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    /**
     * Retrieves a string representation of items currently for sale.
     *
     * @return a formatted string of items
     */
    public synchronized String getItems() {
        StringBuilder sb = new StringBuilder();
        for (Item item : itemsForSale) {
            sb.append(item.toString()).append("\n");
        }
        return sb.toString().trim();
    }

    /**
     * Sends a notification to an agent if they have been outbid.
     *
     * @param agentName name of the agent
     * @param itemID ID of the item
     */
    private void outbidNotification(String agentName, int itemID) {
        System.out.println("Notifying " + agentName + " of being outbid on item " + itemID);
    }

    /**
     * Processes a bid placed on an item.
     *
     * @param itemID ID of the item
     * @param bid bid amount
     * @param agentName name of the bidding agent
     * @return a response indicating the result of the bid
     */
    public synchronized String placeBid(int itemID, double bid, String agentName) {
        for (Item item : itemsForSale) {
            if (item.getId() == itemID) {
                if (bid < item.getMinimumBid()) {
                    return "ERROR: Bid is below the minimum bid";
                }
                if (bid <= item.getCurrentBid()) {
                    return "ERROR: Bid must be higher than the current bid.";
                }

                try {
                    Socket bankSocket = new Socket(bankHost, bankPort);
                    PrintWriter out = new PrintWriter(bankSocket.getOutputStream(), true);
                    BufferedReader in = new BufferedReader(new InputStreamReader(bankSocket.getInputStream()));

                    out.println("BLOCK_FUNDS " + agentName + " " + bid);
                    String bankResponse = in.readLine();

                    if (bankResponse == null || !bankResponse.startsWith("Funds blocked")) {
                        return "ERROR: Unable to block funds.";
                    }
                } catch (IOException e) {
                    return "ERROR: Unable to contact bank to block funds.";
                }

                String previousBidder = item.getHighestBidder();
                item.setCurrentBid(bid, agentName);

                if (previousBidder != null) {
                    outbidNotification(previousBidder, itemID);
                }

                new Thread(() -> {
                    try {
                        Thread.sleep(30000);
                        synchronized (this) {
                            if (item.getHighestBidder().equals(agentName)) {
                                itemsForSale.remove(item);
                            }
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
                return "BID_ACCEPTED";
            }
        }
        return "BID_REJECTED";
    }

    /**
     * Sets the actively bidding status.
     *
     * @param isActive true if bidding is active, false otherwise
     */
    public synchronized void setActivelyBidding(boolean isActive) {
        this.activelyBidding = isActive;
    }

    public static void main(String[] args) {
        if (args.length != 5) {
            System.out.println("USAGE: java AuctionHouse <name> <port> <bankHost> <bankPort> <itemFile.txt>");
            return;
        }

        String name = args[0];
        int port = Integer.parseInt(args[1]);
        String bankHost = args[2];
        int bankPort = Integer.parseInt(args[3]);
        String itemsFilePath = args[4];

        try {
            AuctionHouse auctionHouse = new AuctionHouse(name, port, bankHost, bankPort, itemsFilePath);
            auctionHouse.startServer();
        } catch (IOException e) {
            System.err.println("Failed to start Auction House: " + e.getMessage());
        }
    }

    /**
     * Handles connections with agents interacting with the auction house.
     */
    private static class auctionHandler implements Runnable {
        private final Socket socket;
        private final AuctionHouse auctionHouse;
        private String agentName;

        public auctionHandler(Socket socket, AuctionHouse auctionHouse) {
            this.socket = socket;
            this.auctionHouse = auctionHouse;
        }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

                String registration = in.readLine();
                if (registration != null && registration.startsWith("REGISTER")) {
                    this.agentName = registration.split(" ")[1];
                }

                String request;
                while ((request = in.readLine()) != null) {
                    String[] actions = request.split(" ");
                    String command = actions[0];
                    String response = "";

                    switch (command) {
                        case "GET_ITEMS" -> {
                            response = "GET_ITEMS\n" + auctionHouse.getItems() + "\nEND";
                            out.println(response);
                        }
                        case "PLACE_BID" -> {
                            if (actions.length < 3) {
                                response = "ERROR: Invalid command.";
                            } else {
                                try {
                                    int itemID = Integer.parseInt(actions[1]);
                                    double bidAmount = Double.parseDouble(actions[2]);
                                    response = auctionHouse.placeBid(itemID, bidAmount, this.agentName);
                                } catch (NumberFormatException e) {
                                    response = "ERROR: Invalid number format.";
                                }
                            }
                            out.println(response);
                        }
                        case "QUIT" -> {
                            response = "Disconnecting from the Auction House.";
                            out.println(response);
                            break;
                        }
                        default -> {
                            response = "ERROR: Unknown command.";
                            out.println(response);
                        }
                    }

                    if (command.equals("QUIT")) {
                        break;
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * Represents an item available for bidding in the auction house.
     */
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

        public int getId() {
            return id;
        }

        public double getCurrentBid() {
            return currentBid;
        }

        public double getMinimumBid() {
            return minimumBid;
        }

        public void setCurrentBid(double currentBid, String highestBidder) {
            this.currentBid = currentBid;
            this.highestBidder = highestBidder;
        }

        public String getHighestBidder() {
            return highestBidder == null ? "No Bidder" : highestBidder;
        }

        @Override
        public String toString() {
            return "Item ID: " + id + ", Description: " + description +
                    ", Minimum Bid: " + minimumBid +
                    ", Current Bid: " + currentBid + " by " +
                    (highestBidder == null ? "No Bidder" : highestBidder);
        }
    }
}