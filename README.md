# Limit Order Book & Matching Engine

Folders:
- backend/   Java 21 + Spring Boot + SQLite (saves to lob.db). API on http://localhost:8080
- dashboard/ React + Vite trading dashboard on http://localhost:5173

## Run (two terminals)
Terminal 1 (backend):
    cd backend
    mvn test
    mvn spring-boot:run

Terminal 2 (dashboard):
    cd dashboard
    npm install
    npm run dev

Open http://localhost:5173

## Check the database saves
Place Buy 10 @ 60 and Sell 4 @ 60, stop the backend (Ctrl+C), start it again, refresh.
The book still shows 6 waiting at 60, the trade is in history, and backend/lob.db exists.

## Git (one repo for everything)
    git init && git add . && git commit -m "first commit"
