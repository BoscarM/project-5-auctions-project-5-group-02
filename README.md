
# Distributed Auction System

## Authors
- Tomas Salaz
- Anthony Ivanov
- Oscar McCoy
- Adam Fasulo

## Overview
A distributed auction system implementation that facilitates real-time bidding across multiple 
auction houses with centralized banking services. The system demonstrates distributed systems 
principles including concurrent operations, network communication, and synchronized resource management.

## Implementation

### Technical Requirements
- Java Development Kit (JDK) 8+
- Network connectivity for distributed operations
- Item inventory file

### Usage and Deployment Instructions

1. **Bank Server Initialization**
```bash
java Bank.java
# Default port: 5678
```

2. **Auction House Deployment**
```bash
java AuctionHouse.java <auctionHouseName> <port> <bankHost> <bankPort> <itemInventoryPath>
```

3. **Agent Deployment**
```bash
java Agent.java <agentName> <initialBalance> <bankHost> <bankPort>
```

4. **AutoBidder Agent Deployment**
```bash
java AutoBidderAgent.java <agentName> <initialBalance> <bankHost> <bankPort>
```
### Configuration

#### Item Inventory Format
```
itemID|itemDescription|minimumBidAmount
```

Example:
```
1|Antique Timepiece|1000.00
2|First Edition Book|500.00
3|Vintage Artwork|2500.00
```

## System Bugs and Future Enhancements

### Current Bugs
- There is an out-of-order bug that occurs when you place a bid on an item, where the user has to input the command 
GET_ITEMS again, as the list of items does not automatically update, showing the old version instead.
- Bank and AuctionHouse are aware when an agent wins a bid and purchases an item, but a second agent is not 
made aware that they have lost the bid.

### Future Improvements
- Adding a GUI for better user interaction and smoother bidding processes.
- Updating the list of items as soon as an agent bids on something in order to properly conduct an accurate auction. 
- Fixing agent to agent notifications, such that agents are made aware when they are outbid. 


## USAGE REMINDER

    java Bank.java

    java AuctionHouse.java <auctionHouseName> <auctionHousePort> <bankHost> <bankPort> <..\..\'items.txt'>

    java Agent.java <agentName> <initBalance> <bankHost> <bankPort>

    java AutoBidderAgent.java <agentName> <initBalance> <bankHost> <bankPort>
