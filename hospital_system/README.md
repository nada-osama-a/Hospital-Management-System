# Smart Hospital Management System

## Requirements
JDK 17 or newer.

## IDE setup
Mark these folders as source roots: `src`, `src/core`, `src/frontend`.

## Run
Open a terminal in `hospital_system/src`.

Windows (PowerShell):

    javac -d ../out (Get-ChildItem -Recurse -Filter *.java).FullName
    java -cp ../out main.Main

macOS / Linux:

    javac -d ../out $(find . -name "*.java")
    java -cp ../out main.Main

Data files are saved in a `data` folder where the app is started.

## Sample logins
| Username   | Password      |
|------------|---------------|
| admin      | admin1234     |
| reception  | reception1234 |
| drsmith    | doctor1234    |
| pharmacist | pharmacy1234  |
| accountant | account1234   |
