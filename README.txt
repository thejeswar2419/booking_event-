ONE-COMMAND WINDOWS LAUNCHER
Copy all four script files into your existing event-booking-microservices root (next to pom.xml).
Stop your currently running applications with Ctrl+C in their original terminals before using the launcher.
From PowerShell at the project root: .\start.cmd
The launcher builds, starts five applications in order, checks health and gateway routing, and opens the browser.
To stop only launcher-managed Java processes: .\stop.cmd
Logs: logs/<service>.out.log and logs/<service>.err.log.
The working directory stays at the project root to preserve the existing data/ database paths.
The launcher does not delete database files, kill unrelated processes, or modify Jenkins.
If startup fails, inspect logs and run stop.cmd before retrying.
Windows Stop-Process terminates the managed JVMs; avoid stopping during active writes. The project uses MySQL; start it with docker compose up -d mysql.
Requires existing Java 21, Maven, MySQL (or Docker), and Windows PowerShell 5.1.
