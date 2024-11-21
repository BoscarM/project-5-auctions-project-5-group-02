package Auctions;

import java.io.*;
import java.util.*;
import java.net.*;

public class AuctionHouse {
    private static List<Item> itemsToSell = new ArrayList<>();
    //Bank HOST and PORT will be passed in main to connect to correct bank
    private static String bankHost = " ";
    private static int bankPort = 0;
    private static String AuctionHouseName;
    private static int AuctionHousePort;




    //*Inner Class for creating items for consistency*//
    class Item {
        private int id;
        private String description;
        private double minimumBid;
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