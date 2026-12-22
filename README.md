# Code Complexity Analyzer

A web app that estimates the time and space complexity of Java code.
Paste a snippet and get a Big-O estimate with a short explanation.

![Screenshot](screenshots/home.png)

## Features
- Detects nested loops (for, while, do-while, for-each) and measures nesting depth
- Recognizes logarithmic loops such as `i *= 2` and `n /= 2`
- Handles recursion: linear, halving, and exponential
- Estimates space from arrays, 2D arrays, and growing collections
- Accepts full classes, methods, or plain statements
- Shows friendly error messages for invalid Java
- Saves every analysis to PostgreSQL and shows the history

## Tech stack
Java 21, Spring Boot, JavaParser, Spring Data JPA, PostgreSQL, HTML/CSS/JavaScript

## How it works
1. The browser sends the code to `POST /api/analyze`.
2. JavaParser turns the code into a syntax tree (AST).
3. The analyzer walks up the tree from each loop, counting how many enclosing loops are linear and how many are logarithmic. For recursion, it counts self-calls and checks whether the input is divided.
4. The result is saved to PostgreSQL and returned as JSON.
5. `GET /api/history` returns the 20 most recent analyses.

## Run it locally
1. Install Java 21 and PostgreSQL.
2. Create a database: `CREATE DATABASE complexity_analyzer;`
3. Set your database password in `src/main/resources/application.properties`.
4. Run `.\mvnw spring-boot:run` and open http://localhost:8080.
5. Run the tests with `.\mvnw test`.

## Known limitations
These results are estimates, not proofs. Exact complexity cannot be computed automatically for every program.
- Binary search is over-counted, because its two recursive calls sit in different branches
- Any `*` or `/` in a loop body counts as logarithmic
- A loop that calls another method is not combined with that method's complexity