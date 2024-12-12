package Auctions;

import java.io.*;
import java.net.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Represents a bank system capable of managing accounts, blocked funds,
 * auction houses, and processing financial transactions.
 */
public class Bank {

    // Maps account names to their respective balances.
    private ConcurrentHashMap<String, Double> accounts = new ConcurrentHashMap<>();
    private ConcurrentHashMap<String, Double> blockedFunds = new ConcurrentHashMap<>();
    private ConcurrentHashMap<String, String> auctionHouses = new ConcurrentHashMap<>();

    // Hostname
    private String bankHost;

    /**
     * Entry point of the application. Initializes and starts the bank server.
     *
     * @param args command-line arguments
     * @throws IOException
     */
    public static void main(String[] args) throws IOException {
        int portNumber = 5678; // Hardcoded port number
        Bank bank = new Bank();
        bank.startServer(portNumber);
    }

    /**
     * Starts the bank server and listens for client connections.
     *
     * @param portNumber the port number to bind the server
     * @throws IOException
     */
    private void startServer(int portNumber) throws IOException {
        ServerSocket serverSocket = new ServerSocket(portNumber);
        bankHost = serverSocket.getInetAddress().getHostName();
        System.out.println("Bank is running on port " + portNumber);
        System.out.println("Bank has host name " + bankHost);
        System.out.println("Waiting for connections...");

        while (true) {
            Socket clientSocket = serverSocket.accept();
            new Thread(new BankHandler(clientSocket, this)).start();
        }
    }

    /**
     * Creates a new account with an initial balance.
     *
     * @param accountName the name of the account
     * @param balance the initial balance for the account
     * @return a success or error message
     */
    public synchronized String createAccount(String accountName, double balance) {
        if (accounts.containsKey(accountName)) {
            return "ERROR: Account already exists!";
        }

        accounts.put(accountName, balance);
        blockedFunds.put(accountName, 0.0);

        System.out.println("[LOG] Account created for " + accountName + " with balance " + balance);
        return "Account created for " + accountName + " with balance " + balance;
    }

    /**
     * Blocks a specified amount of funds in the account.
     *
     * @param accountName the name of the account
     * @param balance the amount to block
     * @return a success or error message
     */
    public synchronized String blockFunds(String accountName, double balance) {
        if (!accounts.containsKey(accountName)) {
            return "ERROR: Account DNE";
        }
        if (accounts.get(accountName) < balance) {
            return "ERROR: Insufficient Funds";
        }

        accounts.put(accountName, accounts.get(accountName) - balance);
        blockedFunds.put(accountName, blockedFunds.getOrDefault(accountName, 0.0) + balance);

        System.out.println("[LOG] Funds blocked for " + accountName + ", Curr Balance " + balance);
        return "Funds blocked for " + accountName + ", Curr Balance " + balance;
    }

    /**
     * Unblocks a specified amount of funds in the account.
     *
     * @param accountName the name of the account
     * @param balance the amount to unblock
     * @return a success or error message
     */
    public synchronized String unblockFunds(String accountName, double balance) {
        if (!blockedFunds.containsKey(accountName) || blockedFunds.get(accountName) < balance) {
            return "Error. No blocked funds.";
        }

        blockedFunds.put(accountName, blockedFunds.get(accountName) - balance);
        accounts.put(accountName, accounts.get(accountName) + balance);

        System.out.println("[LOG] Funds unblocked for account: " + accountName + ": " + balance);
        return "Funds unblocked for account: " + accountName;
    }

    /**
     * Transfers funds from one account to another.
     *
     * @param fromAccount the sender's account
     * @param toAccount the recipient's account
     * @param amount the amount to transfer
     * @return a success or error message
     */
    public synchronized String transferFunds(String fromAccount, String toAccount, double amount) {
        if (!blockedFunds.containsKey(fromAccount) || blockedFunds.get(fromAccount) < amount) {
            return "Error. Insufficient blocked funds.";
        }

        if (!accounts.containsKey(toAccount)) {
            return "Error. Recipient account not found.";
        }

        blockedFunds.put(fromAccount, blockedFunds.get(fromAccount) - amount);
        accounts.put(toAccount, accounts.get(toAccount) + amount);

        System.out.println("[LOG] Successfully transferred " + amount + " from " + fromAccount + " to " + toAccount);
        return "Successfully transferred " + amount + " from " + fromAccount + " to " + toAccount;
    }

    /**
     * Retrieves the balance information for a given account.
     *
     * @param accountName the name of the account
     * @return a string containing total, blocked, and available balance
     */
    public synchronized String getBalance(String accountName) {
        if (!accounts.containsKey(accountName)) {
            return "ERROR: Account does not exist.";
        }
        double balance = accounts.get(accountName);
        double blocked = blockedFunds.getOrDefault(accountName, 0.0);
        return "Total: " + (balance + blocked) + ", Blocked: " + blocked + ", Available: " + balance;
    }

    /**
     * Registers an auction house with its host and port information.
     *
     * @param name the name of the auction house
     * @param host the host address of the auction house
     * @param port the port number of the auction house
     * @return a success message
     */
    public synchronized String auctionHouseRegister(String name, String host, int port) {
        auctionHouses.put(name, host + ":" + port);
        System.out.println("[LOG] Auction house " + name + " registered at " + host + ":" + port);
        return "Auction house " + name + " registered at " + host + ":" + port;
    }

    /**
     * Retrieves a list of all registered auction houses.
     *
     * @return a string representation of registered auction houses
     */
    public synchronized String getAuctionHouses() {
        StringBuilder s = new StringBuilder();
        auctionHouses.forEach((name, address) -> s.append(name + " ->  Host:" + bankHost).append(" -> ").append(address).append("\n"));
        s.append("END");
        return s.toString();
    }

    /**
     * Inner class responsible for handling client connections to the bank.
     */
    private static class BankHandler implements Runnable {
        private Socket clientSocket;
        private Bank bank;

        /**
         * Constructs a BankHandler to process client requests.
         *
         * @param clientSocket the client socket
         * @param bank the bank instance
         */
        public BankHandler(Socket clientSocket, Bank bank) {
            this.clientSocket = clientSocket;
            this.bank = bank;
        }

        /**
         * Processes client commands and sends appropriate responses.
         */
        @Override
        public void run() {
            BufferedReader in = null;
            PrintWriter out = null;
            try {
                in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                out = new PrintWriter(clientSocket.getOutputStream(), true);

                String request;
                while ((request = in.readLine()) != null) {
                    System.out.println("[LOG] Received command: " + request);
                    String[] actions = request.split(" ");
                    String command = actions[0];
                    String response = "";

                    try {
                        switch (command) {
                            case "CREATE_ACCOUNT" -> response = bank.createAccount(actions[1],
                                    Double.parseDouble(actions[2]));
                            case "BLOCK_FUNDS" -> response = bank.blockFunds(actions[1],
                                    Double.parseDouble(actions[2]));
                            case "UNBLOCK_FUNDS" -> response = bank.unblockFunds(actions[1],
                                    Double.parseDouble(actions[2]));
                            case "TRANSFER_FUNDS" -> response = bank.transferFunds(actions[1],
                                    actions[2], Double.parseDouble(actions[3]));
                            case "REGISTER_AUCTION_HOUSE" -> {
                                if (actions.length != 4) {
                                    System.out.println("ERROR: REGISTER_AUCTION_HOUSE requires 4 arguments:" +
                                            " <REGISTER> <name> <host> <port>");
                                } else {
                                    response = bank.auctionHouseRegister(actions[1], actions[2], Integer.parseInt(actions[3]));
                                }
                            }
                            case "GET_AUCTION_HOUSES" -> response = bank.getAuctionHouses();
                            case "GET_BALANCE" -> response = bank.getBalance(actions[1]);
                            case "REGISTER_AGENT" -> {
                                if (actions.length != 3) {
                                    System.out.println("[ERROR] REGISTER_AGENT requires 3 arguments:" +
                                            " <REGISTER> <name> <initBalance>");
                                } else {
                                    response = bank.createAccount(actions[1], Double.parseDouble(actions[2]));
                                }
                            }
                            default -> response = "ERROR! UNKNOWN COMMAND";
                        }
                    } catch (NumberFormatException e) {
                        response = "ERROR! Invalid number format.";
                        System.err.println("[LOG] NumberFormatException: " + e.getMessage());
                    } catch (ArrayIndexOutOfBoundsException e) {
                        response = "ERROR! Missing args.";
                        System.err.println("[LOG] ArrayIndexOutOfBoundsException: " + e.getMessage());
                    }

                    out.println(response);
                    System.out.println("[LOG] Processed command: " + command + " | Response: " + response);
                }
            } catch (IOException e) {
                System.err.println("[LOG] IOException in BankHandler: " + e.getMessage());
            } finally {
                try {
                    if (in != null) {
                        in.close();
                    }
                    if (out != null) {
                        out.close();
                    }
                    clientSocket.close();
                } catch (IOException e) {
                    System.err.println("[LOG] Failed to close all resources in BankHandler: " + e.getMessage());
                }
            }
        }
    }
}