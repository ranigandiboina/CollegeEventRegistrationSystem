COLLEGE EVENT REGISTRATION SYSTEM
Technology: Java 25, JavaFX 25, CSV file handling (no database)

SETUP
1. Extract this folder.
2. Open the CollegeEventRegistrationSystem folder in VS Code.
3. Keep Main.java inside the src folder.
4. Make sure JavaFX SDK is extracted at C:\javafx-sdk-25.
5. Open Terminal in VS Code. Ensure the terminal path is the project folder.

COMPILE (PowerShell):
javac --module-path "C:\javafx-sdk-25\lib" --add-modules javafx.controls -d out src\Main.java

RUN (PowerShell):
java --module-path "C:\javafx-sdk-25\lib" --add-modules javafx.controls -cp out Main

The app creates a data folder automatically. It stores events in data/events.csv
and student registrations in data/registrations.csv.
