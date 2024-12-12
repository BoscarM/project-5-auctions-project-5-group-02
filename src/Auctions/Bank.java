package Auctions;

import java.io.*;
import java.net.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Represents the Bank system responsible for managing accounts, handling funds,
 * and interacting with auction houses and agents.
 */
public class Bank {

    // Maps for tracking balances
    private ConcurrentHashMap<String, Double> accounts = new ConcurrentHashMap<>();
    private ConcurrentHashMap<String, Double> blockedFunds = new ConcurrentHashMap<>();
    private ConcurrentHashMap<String, String> auctionHouses = new ConcurrentHashMap<>();
    private String bankHost;

    /**
     * Main entry point to start the Bank server.
     *
     * @throws IOException
     */
    public static void main(String[] args) throws IOException {
        int portNumber = 5678; // Hardcoded port number
        Bank bank = new Bank();
        bank.startServer(portNumber);
    }

    /**
     * Starts the Bank server to listen for incoming client connections.
     *
     * @param portNumber the port number the server listens on.
     * @throws IOException
     */
    private void startServer(int portNumber) throws IOException {
        ServerSocket serverSocket = new ServerSocket(portNumber);
        bankHost = serverSocket.getInetAddress().getHostName();
        System.out.println("Bank is running on port " + portNumber);
        System.out.println("Bank has host name " + serverSocket.getInetAddress().getHostName());
        System.out.println("Waiting for connections...");

        while (true) {
            Socket clientSocket = serverSocket.accept();
            new Thread(new BankHandler(clientSocket, this)).start();
        }
    }

    /**
     * Creates a new account for an agent or auction house.
     *
     * @param accountName the name of the account.
     * @param balance the initial balance of the account.
     * @return a response indicating success or failure.
     */
    public synchronized String createAccount(String accountName, double balance) {
        if (accounts.containsKey(accountName)) return "ERROR: Account already exists!";

        accounts.put(accountName, balance);
        blockedFunds.put(accountName, 0.0);

        System.out.println("[LOG] Account created for " + accountName + " with balance " + balance);
        return "Account created for " + accountName + " with balance " + balance;
    }

    /**
     * Blocks funds from an account for a pending transaction.
     *
     * @param accountName the name of the account.
     * @param balance the amount to block.
     * @return a response indicating success or failure.
     */
    public synchronized String blockFunds(String accountName, double balance) {
        System.out.println("[DEBUG] Attempting to block funds: Account = "
                + accountName + ", Amount=" + balance);

        if (!accounts.containsKey(accountName)) {
            return "ERROR: Account does not exist.";
        }
        if (accounts.get(accountName) < balance) {
            return "ERROR: Insufficient Funds.";
        }

        accounts.put(accountName, accounts.get(accountName) - balance);
        blockedFunds.put(accountName, blockedFunds.getOrDefault(accountName, 0.0) + balance);

        System.out.println("[LOG] Funds blocked for " + accountName + ", Amount=" + balance);
        return "Funds blocked for " + accountName;
    }

    /**
     * Unblocks funds previously blocked from an account.
     *
     * @param accountName the name of the account.
     * @param balance the amount to unblock.
     * @return a response indicating success or failure.
     */
    public synchronized String unblockFunds(String accountName, double balance) {
        if (!blockedFunds.containsKey(accountName) || blockedFunds.get(accountName) < balance) {
            return "ERROR: No blocked funds available.";
        }

        blockedFunds.put(accountName, blockedFunds.get(accountName) - balance);
        accounts.put(accountName, accounts.get(accountName) + balance);

        System.out.println("[LOG] Funds unblocked for account: "
                + accountName + ", Amount=" + balance);
        return "Funds unblocked for " + accountName;
    }

    /**
     * Transfers funds from one account to another after a successful transaction.
     *
     * @param fromAccount account from which funds are transferred.
     * @param toAccount account to which funds are transferred.
     * @param amount amount to transfer.
     * @return a response indicating success or failure.
     */
    public synchronized String transferFunds(String fromAccount,
                                             String toAccount, double amount) {
        if (!blockedFunds.containsKey(fromAccount) || blockedFunds.get(fromAccount) < amount) {
            return "ERROR: Insufficient blocked funds.";
        }

        if (!accounts.containsKey(toAccount)) {
            return "ERROR: Recipient account does not exist.";
        }

        blockedFunds.put(fromAccount, blockedFunds.get(fromAccount) - amount);
        accounts.put(toAccount, accounts.get(toAccount) + amount);

        System.out.println("[LOG] Successfully transferred " + amount
                + " from " + fromAccount + " to " + toAccount);
        return "Successfully transferred " + amount + " from " + fromAccount + " to " + toAccount;
    }

    /**
     * Retrieves the balance of an account.
     *
     * @param accountName the name of the account.
     * @return a formatted string containing the account balance details.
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
     * Registers an auction house with the bank.
     *
     * @param name name of the auction house.
     * @param host hostname of the auction house.
     * @param port port number of the auction house.
     * @return a response indicating success or failure.
     */
    public synchronized String auctionHouseRegister(String name, String host, int port) {
        auctionHouses.put(name, host + ":" + port);

        System.out.println("[LOG] Auction house " + name + " registered at " + host + ":" + port);
        return "Auction house " + name + " registered at " + host + ":" + port;
    }

    /**
     * Retrieves a list of all registered auction houses.
     *
     * @return a formatted string containing the details of registered auction houses.
     */
    public synchronized String getAuctionHouses() {
        StringBuilder s = new StringBuilder();
        auctionHouses.forEach((name, address) -> s.
                append(name).append(" -> Host:").append(bankHost).
                        append(" -> ").append(address).append("\n"));
        s.append("END");
        return s.toString();
    }

    /**
     * Inner class to handle incoming client connections to the bank.
     */
    private static class BankHandler implements Runnable {
        private Socket clientSocket;
        private Bank bank;

        /**
         * Constructs a new BankHandler instance.
         *
         * @param clientSocket the client socket.
         * @param bank Bank instance.
         */
        public BankHandler(Socket clientSocket, Bank bank) {
            this.clientSocket = clientSocket;
            this.bank = bank;
        }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                 PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)) {

                String request;
                while ((request = in.readLine()) != null) {
                    System.out.println("[LOG] Received command: " + request);
                    String[] actions = request.split(" ");
                    String command = actions[0];
                    String response;

                    try {
                        switch (command) {
                            case "CREATE_ACCOUNT" ->
                                    response = bank.createAccount(actions[1],
                                            Double.parseDouble(actions[2]));
                            case "BLOCK_FUNDS" ->
                                    response = bank.blockFunds(actions[1],
                                            Double.parseDouble(actions[2]));
                            case "UNBLOCK_FUNDS" ->
                                    response = bank.unblockFunds(actions[1],
                                            Double.parseDouble(actions[2]));
                            case "TRANSFER_FUNDS" ->
                                    response = bank.transferFunds(actions[1],
                                            actions[2], Double.parseDouble(actions[3]));
                            case "REGISTER_AUCTION_HOUSE" ->
                                    response = bank.auctionHouseRegister(actions[1],
                                            actions[2], Integer.parseInt(actions[3]));
                            case "GET_AUCTION_HOUSES" ->
                                    response = bank.getAuctionHouses();
                            case "GET_BALANCE" ->
                                    response = bank.getBalance(actions[1]);
                            default ->
                                    response = "ERROR: Unknown command.";
                        }
                    } catch (NumberFormatException e) {
                        response = "ERROR: Invalid number format.";
                    } catch (ArrayIndexOutOfBoundsException e) {
                        response = "ERROR: Missing arguments.";
                    }

                    out.println(response);
                    System.out.println("[LOG] Processed command: " + command + " | Response: " + response);
                }
            } catch (IOException e) {
                System.err.println("[LOG] IOException in BankHandler: " + e.getMessage());
            } finally {
                try {
                    clientSocket.close();
                } catch (IOException e) {
                    System.err.println("[LOG] Failed to close client socket: " + e.getMessage());
                }
            }
        }
    }
}
