# Assignment 6 - Bank Client-Server Application (TCP + JDBC + MySQL)

## Folder structure
```
BankApp/
  sql/schema.sql                 <- creates database "bankdb", tables, 3 sample accounts
  lib/                           <- put mysql-connector-j-8.0.33.jar here
  src/com/bank/server/
      BankServer.java            <- ServerSocket, accepts clients (Task 1)
      ClientHandler.java         <- one thread per client, commands + validation (Tasks 2, 6)
      BankDAO.java               <- JDBC + PreparedStatement + transactions (Tasks 3, 4, 5)
      DBConnection.java          <- JDBC connection (edit your MySQL password here)
      InvalidTransactionException.java  <- custom exception (Task 6)
  src/com/bank/client/
      BankClient.java            <- Socket client, console menu (Tasks 1, 2, 6)
  compile.bat   run-server.bat   run-client.bat
  out/                           <- compiled classes (created by compile.bat)
```

## How to run (Windows)
1. Install MySQL and make sure it is running.
2. Run `sql\schema.sql` in MySQL (Workbench: File > Open SQL Script > click the lightning icon).
3. Download `mysql-connector-j-8.0.33.jar` into the `lib` folder:
   https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar
4. Open `src\com\bank\server\DBConnection.java` and set your MySQL `USER` and `PASSWORD`.
5. Double-click `compile.bat` (it must say "Compile OK").
6. Double-click `run-server.bat` (keep the window open).
7. Double-click `run-client.bat` and log in.

`compile.bat`, `run-server.bat` and `run-client.bat` assume your JDK is at `C:\JAVA\jdk-1.8`.
If yours is elsewhere, change the `JAVA_HOME` line at the top of each file.

## Sample logins
| Account | PIN  | Name         |
|---------|------|--------------|
| 1001    | 1234 | Aarav Singh  |
| 1002    | 4321 | Priya Verma  |
| 1003    | 1111 | Rohan Mehta  |

## Which file covers which task
| Task | Where |
|------|-------|
| 1. TCP client-server with Socket / ServerSocket | `BankServer`, `BankClient` |
| 2. Balance, deposit, withdraw | `ClientHandler`, `BankDAO`, `BankClient` menu |
| 3. JDBC connectivity | `DBConnection`, `BankDAO` |
| 4. PreparedStatement | every query in `BankDAO` |
| 5. Transaction history in the database | `transactions` table, written in `BankDAO.transact()` |
| 6. Exception handling | `InvalidTransactionException`, `SQLException` handling in `ClientHandler`, network handling in `BankClient` |

## Protocol (text, one line per message)
```
LOGIN <acc> <pin>  BALANCE  DEPOSIT <amt>  WITHDRAW <amt>  HISTORY  QUIT
replies start with: OK  |  ERROR  |  BYE
```

## Notes
- Deposit/withdraw run as one database transaction (commit on success, rollback on any failure).
- The PIN is stored as plain text to keep the assignment simple. A real bank would store a hash.
- The port (5000) is set in `BankServer.java` and `BankClient.java`; change both if you change it.
