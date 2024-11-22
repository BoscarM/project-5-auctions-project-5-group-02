package Auctions;

import java.io.*;
import java.util.*;
import java.net.*;

public class AuctionHouse {
    private final List<Item> items;
    private final String name;
    private final int port;
    private final String bankHost;
    private final int bankPort;

    public  AuctionHouse (String name, int port, String bankHost, int bankPort) {
        this.name = name;
        this.port = port;
        this.bankHost = bankHost;
        this.bankPort = bankPort;
        this.items = new ArrayList<Item>();
        initItems();
    }

    // Initialize items for auction house
    private void initItems() {}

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

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public synchronized String getItems(){
        StringBuilder sb = new StringBuilder();
        for (Item item: items) {
            sb.append(item).append("\n");
        }
        return sb.toString();
    }

    public synchronized String placeBid (int itemID, double bid, String agentName){
        for (Item item: items) {
            if (item.getId() == itemID) {
                if (bid > item.getCurrentBid()){
                    item.setCurrentBid(bid, agentName);
                    return "BID_ACCEPTED";
                }
                return "BID_REJECTED";
            }
        }
        //Item Not Found
        return "BID_REJECTED";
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

                    switch (command){
                        case "GET_ITEMS" -> {
                            response = auctionHouse.getItems();
                            break;
                        }
                        /*IMPLEMENT OTHER CASES*/


                    }
                    out.println(response);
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
        public void setCurrentBid(double currentBid, String highestBidder) {
            this.currentBid = currentBid;
            this.highestBidder = highestBidder;
        }
        @Override
        public String toString() {
            return "Item ID: " + id + ", Description: " + description + ", Minimum Bid: " + minimumBid +
                ", Current Bid: " + currentBid + " by " + (highestBidder == null ? "No Bidder" : highestBidder);
        }
    }
}