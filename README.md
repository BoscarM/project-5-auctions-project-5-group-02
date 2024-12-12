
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

## System Limitations and Future Enhancements

### Current Limitations
- There is an out-of-order bug that occurs when you place a bid on an item, where the user has to input the command
   GET_ITEMS again, as the list of items does not automatically update, showing the old version instead.
- Bidder notification system requires optimization
- Limited persistence capabilities
- Basic user interface implementation
- Network timeout handling needs enhancement

### Future Improvements
- Adding a GUI for better user interaction and smoother bidding processes.

2. Persistent data storage integration
3. Advanced user interface development
4. Comprehensive auction history tracking
5. Enhanced network resilience features


## USAGE REMINDER

    java Bank.java

    java AuctionHouse.java <auctionHouseName> <auctionHousePort> <bankHost> <bankPort> <..\..\'items.txt'>

    java Agent.java <agentName> <initBalance> <bankHost> <bankPort>
