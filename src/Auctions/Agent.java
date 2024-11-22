package Auctions;

import java.io.*;
import java.util.*;
import java.net.*;

public class Agent {
    private static String bankHost = "";
    private static int bankPort = 0;
    private static String agentName;
    private static double initialBalance;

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
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);){

                System.out.println("Connected to " + auctionHost + ":" + auctionPort + "\n");
                System.out.println("Enter Commands ie. GET_ITEMS or  PLACE_BID <itemId> <bidAmount> ");

                while (true){
                    String command = scanner.nextLine();
                    out.println(command);
                    String response = in.readLine();
                }
            }

        }
    }

    private static void registerWithBank() throws IOException {
        try (Socket socket = new Socket(bankHost, bankPort);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);){

            out.println("REGISTER_AGENT " + agentName + " " + initialBalance);
        }
    }

    private static String getAuctionHouses() throws IOException {
        try (Socket socket = new Socket(bankHost, bankPort);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);){

            out.println("GET_AUCTION_HOUSES");
            return in.readLine();
        }
    }
}
