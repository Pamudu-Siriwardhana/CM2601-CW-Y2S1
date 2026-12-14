# Urban Wildlife Rescue Coordination System

A Java command-line application for coordinating urban wildlife rescues. It records reported incidents, calculates how urgent each one is, finds suitable rescue teams and tracks every incident until it is closed. All data is stored in CSV files.

Developed for the CM2601 Object Oriented Development module.

## Features

- Report incidents involving birds, mammals, reptiles and amphibians
- Calculate a priority score and category for each incident
- Register rescue teams with their members, skills and equipment
- Search for suitable teams for one or several incidents at the same time
- Assign teams, starting with the highest-priority incident
- Track the status of each incident
- Generate rescue reports filtered by type and date
- Save and reload data, skipping and logging invalid records

## Requirements

- JDK 17 or newer
- JUnit 5, only needed to run the tests

## Getting Started

Clone the repository:

```
git clone https://github.com/Pamudu-Siriwardhana/CM2601-CW-Y2S1.git
cd CM2601-CW-Y2S1
```

Compile and run on Windows PowerShell:

```powershell
javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java -cp out wildliferescue.Main
```

Compile and run on macOS or Linux:

```bash
javac -d out $(find src -name "*.java")
java -cp out wildliferescue.Main
```

To use IntelliJ IDEA, open the project folder, mark `src` as the Sources Root and run the `Main` class.

## User Roles

**Reporter**
- Report an incident
- Check an incident using its ID and the contact details given in the report

**Rescue Coordinator**
- Record incidents reported by phone
- View, filter and reassess incidents
- Register, update and search for rescue teams
- Assign teams and update incident statuses
- Generate reports, and load or save data

**Rescue Team**
- View the incidents assigned to the team
- Update the status of those incidents

## Priority Calculation

The score is the total of four factors, which are calculated concurrently.

| Factor | Points |
| --- | --- |
| Animal condition | Injured 30, Trapped 25, Abandoned 20, Displaced 10 |
| Immediate danger | Yes 30, No 0 |
| Number of animals | One 5, two to five 10, six or more 15 |
| Location risk | High 20, Medium 10, Low 5 |

The total score decides the category.

| Category | Score |
| --- | --- |
| Critical | 70 or more |
| High | 50 to 69 |
| Medium | 30 to 49 |
| Low | Below 30 |

Incidents in the same category are ordered by the time they were reported, earliest first.

## Team Matching

A team is suitable for an incident when it:

- is available and has not reached its maximum number of incidents
- handles that type of animal
- has the required skills
- has all the required equipment

Every incident needs the handling skill for its animal type, such as "bird handling". Injured animals also need "first aid", and trapped animals also need "extraction".

Suitable teams are listed with the most specialised teams first, then those with the lowest workload.

## Incident Status

| Current status | Can change to |
| --- | --- |
| Pending Assignment | Assigned, Cancelled |
| Assigned | In Progress, Pending Assignment, Cancelled |
| In Progress | Completed, Pending Assignment, Cancelled |
| Completed | Final status |
| Cancelled | Final status |

Only the rescue coordinator can return an incident to Pending Assignment.

## Data Storage

The application creates the `data` folder and its files when they are first needed.

| Location | Contents |
| --- | --- |
| data/incidents.csv | Reported incidents |
| data/teams.csv | Registered rescue teams |
| data/reports | Generated reports |
| data/error_log.txt | Skipped records and file errors |

The `data` folder is not included in the repository.

## Project Structure

| Package | Purpose |
| --- | --- |
| wildliferescue | Main class that starts the application |
| wildliferescue.model | Incidents, animals, teams, people and value classes |
| wildliferescue.service | Priority calculation, incident management, team matching and coordination |
| wildliferescue.file | Reading and writing CSV files, reports and the error log |
| wildliferescue.ui | Console menus and input validation |
| wildliferescue.exception | Custom exceptions |

The source code is in `src` and the tests are in `test`.

## Object Oriented Design

- **Abstraction:** `Person` is an abstract class that defines what every person in the system must provide.
- **Inheritance:** `Reporter` and `TeamMember` extend `Person`, and all custom exceptions extend `RescueException`.
- **Polymorphism:** each type of person provides its own version of `getRole`.
- **Encapsulation:** fields are private, and collections are returned as unmodifiable views where needed.

## Testing

The project has 74 JUnit 5 tests covering the model, service and file packages.

To run them in IntelliJ IDEA:

1. Mark the `test` folder as the Test Sources Root.
2. Add the library `org.junit.jupiter:junit-jupiter:5.14.0` from Maven with Test scope.
3. Right-click the `test` folder and select Run 'All Tests'.

## Author

Pamudu Siriwardhana