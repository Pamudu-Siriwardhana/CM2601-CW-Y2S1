# Urban Wildlife Rescue Coordination System

A Java command-line application that records wildlife incidents, scores their priority,
matches rescue teams and keeps the data in CSV files.

## Run
Requires JDK 17 or newer. From the project folder:

    javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
    java -cp out wildliferescue.Main

## Data
The application creates the data folder and its files when they are first needed:
- data/incidents.csv is created when the first incident is reported
- data/teams.csv is created when the first team is registered
- data/reports holds the saved reports
- data/error_log.txt holds skipped rows and file errors