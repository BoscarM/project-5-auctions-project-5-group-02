# Empty Project Template
## Authors
- Tomas Salaz
- Anthony Ivanov
- Oscar McCoy
- Adam Fasulo


# Distributed Auction System

## Overview
A distributed auction system implementation that facilitates real-time bidding across multiple auction houses with centralized banking services. The system demonstrates distributed systems principles including concurrent operations, network communication, and synchronized resource management.

## Architecture

### System Components

1. **Central Bank**
   - Manages account creation and balance tracking
   - Handles fund blocking and transfer operations
   - Maintains auction house registry
   - Ensures transaction integrity across the system

2. **Auction Houses**
   - Manages auction listings and bid processing
   - Maintains inventory of available items
   - Implements automated item rotation system
   - Processes concurrent bid operations
   - Enforces bidding timeouts and winner selection

3. **Agent Interface**
   - Supports both manual and automated bidding operations
   - Provides real-time balance monitoring
   - Enables multi-auction house participation
   - Implements automated bidding strategies (via AutoBidderAgent)

## Implementation

### Technical Requirements
- Java Development Kit (JDK) 8+
- Network connectivity for distributed operations
- Item inventory file system

### Deployment Instructions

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

## Technical Specifications

### Core Features
- Distributed architecture supporting multiple concurrent auction houses
- Real-time bidding system with automatic timeout management
- Synchronized fund management system
- Dynamic inventory management
- Automated bidding capability
- Network resilience and error handling

### Implementation Details
- Socket-based network communication
- Thread-safe operations using Java synchronization
- Concurrent data structures for reliable state management
- Comprehensive network validation and host resolution
- Resource management with proper cleanup protocols

### Security Measures
- Synchronized fund operations
- Validated bid processing
- Protected transaction management
- Secure network communication protocols

## System Limitations and Future Enhancements

### Current Limitations
- Bidder notification system requires optimization
- Limited persistence capabilities
- Basic user interface implementation
- Network timeout handling needs enhancement

### Planned Improvements
1. Enhanced notification system implementation
2. Persistent data storage integration
3. Advanced user interface development
4. Comprehensive auction history tracking
5. Enhanced network resilience features

## Development Insights

### Technical Achievements
- Implementation of distributed systems architecture
- Robust socket programming implementation
- Concurrent operation management
- Resource allocation and cleanup protocols
- Network failure handling mechanisms

### Best Practices
- Thread-safe operation implementation
- Proper resource management
- Structured error handling
- Clear system architecture
- Modular component design

## Documentation

### API Documentation
Comprehensive documentation for all components is available in the source code. Each class includes detailed method descriptions and usage examples.

### System Requirements
- Operating System: Platform independent
- Java Runtime Environment: Version 8 or higher
- Network: TCP/IP connectivity
- Storage: Sufficient for maintaining auction inventory and transaction records

## Project Status
This project is currently in a stable release state with ongoing maintenance and feature development.

## Contributors
[Author Name]  
Department of Computer Science  
[University Name]

## License
This project is provided for educational purposes. All rights reserved.

---
For technical inquiries or collaboration opportunities, please contact [contact information].

Inside your project you should have the following structure:
## At the top level:
### README.md
This file right here. Make sure you edit it to describe your project
### .gitignore
This file tells git which files to you should not track with version control
### Jar file(s)
Executable jar file(s) with all resources needed to run.

## src/ folder
This contains your source code, organized into one or more packages.

## doc/ folder
Includes all documentation other than this README

### Object design diagram

The object design document should be in PDF format.
First page/slide is object diagram, with description of objects on the next page(s).

On more complicated projects, you may need additional diagrams to
clearly describe subcomponents.

### Other documentation

If you found it useful to document your projects in other ways (class
diagrams, algorithm description, tables of events, etc.) put the
documents here.

## resources/ folder
GERT
This is an optional folder that you'll include if you are using any
resource files (sounds, images, etc.)

## .github/ folder
This folder may be automatically generated by the Github Classroom bot and updated when we change the autograder settings.
You should not change anything here, but you may need to pull the changes from the server before you will be able to push your own code.

## Project Assignments 
we are all still planning but have made the classes and methods that will be needed


## USAGE

    java Bank.java

    java AuctionHouse.java <auctionHouseName> <auctionHousePort> <bankHost> <bankPort> <..\..\'items.txt'>

    java Agent.java <agentName> <initBalance> <bankHost> <bankPort>
