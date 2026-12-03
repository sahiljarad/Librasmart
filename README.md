# LibraSmart - Library Management System (Spring Boot + React + MySQL)

A full stack library system with JWT login, role based access (ADMIN / MEMBER),
book management, search with pagination, and borrow / return with due dates.
Admins can upload optional JPEG, PNG, or GIF book covers (up to 5 MB); cover images are stored in MySQL.

## Tech stack
- Backend: Java 17, Spring Boot 3.3, Spring Security 6 (JWT), Spring Data JPA / Hibernate, MySQL, Bean Validation, springdoc (Swagger), JUnit 5 + Mockito
- Frontend: React 18, Vite, React Router, Axios
- Extras: global exception handling, DTO records, BCrypt password hashing, Dockerfile + docker-compose

## Prerequisites
JDK 17 or newer, Maven 3.9+ (or Eclipse / IntelliJ / VS Code with Maven support), MySQL 8, Node.js 18+

## Run the backend
1. Start MySQL. The database `libradb` is created automatically.
2. Open `backend/src/main/resources/application.properties` and set your MySQL user and password
   (default is root / root, or set environment variables DB_USER and DB_PASSWORD).
3. In the `backend` folder run:  `mvn spring-boot:run`
   (or run LibraApplication.java from your IDE)
4. API: http://localhost:8080  |  Swagger UI: http://localhost:8080/swagger-ui.html

On the first startup, provide a unique administrator email and a password of at least 12 characters using
`BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD`. The admin account is created only if that email is not
already registered. Clear these variables after the initial startup; restarting the app will not reset the password.
Without these variables, the app does not create an administrator account. Members can create their own accounts
from the Register page. The first startup also adds 8 sample books.

For PowerShell, set the two environment variables before starting the backend:

```powershell
$env:BOOTSTRAP_ADMIN_EMAIL = "your-admin@example.com"
$env:BOOTSTRAP_ADMIN_PASSWORD = "use-a-unique-password-of-at-least-12-characters"
mvn spring-boot:run
```

## Run the frontend
In the `frontend` folder run:
    npm install
    npm run dev
Open http://localhost:5173

## Open on mobile / tablet (same Wi-Fi)
1. Start the backend and run `npm run dev` in `frontend` (it already listens on the network).
2. Find your PC's IP (e.g. 192.168.1.20) and open `http://192.168.1.20:5173` on the phone.
   The frontend automatically calls the backend on the same IP (port 8080); CORS allows local network addresses.
3. After deploying the frontend, set the env var `CORS_ORIGINS=https://your-site.com` for the backend
   and `VITE_API_URL=https://your-api.com/api` when building the frontend.

## Run with Docker (backend + MySQL)
Set `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` in the environment, then run
`docker compose up --build` in this folder and start the frontend as above.

## Run tests
In the `backend` folder run:  `mvn test`

## REST API
| Method | URL | Who | Purpose |
|--------|-----|-----|---------|
| POST | /api/auth/register | public | Create a MEMBER account, returns JWT |
| POST | /api/auth/login | public | Login, returns JWT |
| GET | /api/books?search=&page=0&size=6 | logged in | Search + paginate books |
| GET | /api/books/{id} | logged in | One book |
| POST | /api/books | ADMIN | Add book |
| PUT | /api/books/{id} | ADMIN | Update book |
| DELETE | /api/books/{id} | ADMIN | Delete book (blocked if borrowed) |
| POST | /api/borrow/{bookId} | logged in | Borrow a book (14 days, max 3 at a time) |
| POST | /api/borrow/{borrowingId}/return | owner or ADMIN | Return a book |
| GET | /api/borrow/my | logged in | My borrowings |
| GET | /api/borrow/all | ADMIN | All borrowings |
| GET | /api/borrow/stats | ADMIN | Dashboard numbers |
| GET | /api/borrow/analytics?months=6 | ADMIN | Monthly loan activity, popular books, and category inventory (1-12 months) |

The admin dashboard includes selectable lending trends, popular titles, collection availability by category,
searchable and status-filtered borrowing records, and CSV export of the currently filtered records.

To call protected endpoints in Postman: log in first, copy the "token" from the response,
then open the Authorization tab, choose Bearer Token and paste it.

## Business rules (good interview talking points)
- A book cannot be borrowed when no copies are available.
- A member cannot borrow the same book twice, and has a limit of 3 active loans.
- Returning a book adds the copy back. Only the owner or an admin can return it.
- A book that is currently borrowed cannot be deleted, and total copies cannot go below the borrowed count.
- Overdue = not returned and due date is in the past.

## Ideas to extend (do one and you can say you built it)
- Fine calculation for overdue books
- Refresh tokens, or move the JWT to an httpOnly cookie
- Book cover upload
- Integration tests with @SpringBootTest and Testcontainers
- Deploy backend to Render / Railway and frontend to Vercel / Netlify


---
Developed by **Sahil Jarad**
