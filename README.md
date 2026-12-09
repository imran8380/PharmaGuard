# PharmaGuard

Desktop pharmacy inventory and FEFO (First-Expired, First-Out) dispensing management application built with Java Swing, JDBC, and Maven.

## Key Features
- **FEFO Batch & Expiry Management:** Prioritizes dispensing from batches with the earliest expiry date and tracks valid, near-expiry, and expired stock.
- **Priority Expiry Watchlist:** Highlights expiring medicines so they can be handled or disposed of on time.
- **Daily & Monthly Sales Reports:** Supports date-filtered daily sales and monthly sales summaries.
- **Role-Based Access & Invoicing:** Provides structured workflows for management/staff along with invoice generation.

## Tech Stack
- **Language & UI:** Java, Java Swing
- **Build Tool:** Apache Maven (`pom.xml`)
- **Database:** MySQL via JDBC (`DBConnection.java`)

## Setup & Running
1. Start MySQL and ensure the database schema and credentials in `src/main/java/pharmaguard/DBConnection.java` match your environment.
2. Open the project in IntelliJ IDEA or build with Maven:
   ```bash
   mvn clean package
