# NeonBus — Java Bus Booking Web App (MySQL)

Plain JDK 11+ and JDBC. No Maven or frameworks. The only external file is the MySQL driver jar.

## Run (Windows PowerShell)
    cd busbooking
    $env:DB_USER="root"; $env:DB_PASS="your_password"
    mkdir lib -Force; curl.exe -L -o lib\mysql-connector-j-8.4.0.jar https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar
    mkdir out -Force; javac -d out -cp "lib/*" (Get-ChildItem -Recurse src -Filter *.java).FullName
    java -cp "out;lib/*" com.busbook.Main
## Run (Mac/Linux)
    DB_USER=root DB_PASS=your_password ./run.sh
Open http://localhost:8080. Tables and the demo buses are created on first start; an older NeonBus database is
upgraded automatically (accounts kept, demo buses and old bookings reset).

## The experience
- **Sign-in is a "passenger pass"** (a ticket) next to an animated map that keeps drawing random routes.
- **Search by tapping the map.** Tap a city = FROM, tap another = TO, and the search runs. The dropdowns still work.
- **The timetable is a departure board.** Every bus is a bar on a 24-hour timeline (departure -> arrival), night hours
  (9 pm - 5 am) are hatched, and bars are coloured by type. Filter by type / time of day / max fare; sort by earliest,
  cheapest, fastest, top rated.
- **Seats are a horizontal cabin cutaway** with the driver at the front. Seaters are chairs (rows 1..10, seats A/B/C/D),
  sleepers are long berths on stacked **upper and lower decks** (U1-U18, L1-L18). Booked seats are hatched and locked.
- **Who booked what is visible.** Booked seats are pink (booked by a woman, ♀) or blue (booked by a man, ♂); only gender is
  ever shown, never names. The first two rows of the main cabin / lower deck are **ladies seats** (pink outline): the
  passenger form only allows Female for them and the server rejects anything else.
- **Your ticket builds itself** in a live panel beside the cabin: route, coach, registration number, boarding/drop
  points, seats, passenger names as you type them, and the fare.
- **Hold to stamp.** Payment (demo, nothing is charged) is confirmed by pressing and holding a button for one second.
  The ticket then prints out of a slot and gets stamped CONFIRMED.
- **My tickets**: Upcoming / Completed / Cancelled, print, cancel (seats are released).

## Pick-up and drop points
After choosing a seat, the passenger picks an exact point in each city. The list is in `model/CityPoints.java`.
These are demo points: check them before real use. Times shown are for the city, not for each point.

## Women-only seats
The first two rows are ladies seats. The seat beside a woman can only be booked by a woman.
Exception: people on the same booking (for example a couple) may sit together.

## Long routes
Buses whose full route is over 500 km are sleepers only (`SLEEPER_ONLY_KM` in `repo/SeedData.java`).

## Accounts
- **Forgot password:** "Forgot password?" on the sign-in card -> enter your email -> a 6-digit code (valid 10 minutes, 5 tries, single use)
  is generated. There is no mail server in this demo, so the code is **printed in the server window (PowerShell)**.
  To send real email, write a class that implements `service/Mailer` and pass it to `AuthService` in `Main`.
  Resetting signs the account out everywhere.
- **Profile:** open "Profile" in the top bar to edit username, email and mobile number.
- **Delete account:** from the same page (asks for your password). Removes the account and all its tickets; seats are released.

## Tickets
- **Download ticket (PDF)** on the confirmation page and under My tickets (upcoming and completed). Cancelled tickets have no download,
  and the server refuses it too. The PDF is generated in pure Java (`pdf/TicketPdf`), no library.

## National network
65 cities and 61 buses from Srinagar to Kanyakumari and Ahmedabad to Guwahati, including long north-south trunk services
(for example Delhi -> Bengaluru, about 2,160 km). On start-up any demo bus that is missing is added; existing bookings are untouched.

## Routes with stops
Board at any stop, leave at any later stop (Mumbai -> Pune lists the Mumbai -> Bengaluru coaches). Fare is proportional
to distance. Seats are tracked per stretch; booking runs in one transaction that locks the bus row, checks overlaps,
then inserts.

## Bus photos
The "Bus & photo" tab shows `web/img/buses/<bus id>.jpg` if it exists, otherwise a technical line drawing.
Bus ids are b1 ... b17 (see src/com/busbook/repo/SeedData.java).

## Code map
    model/      Bus (abstract) -> SeaterBus / SleeperBus / LuxuryBus, BusFactory, Stop, Passenger, User, Booking
    repo/       repository interfaces + Jdbc* MySQL implementations, Database (transactions, schema versioning), SeedData
    service/    AuthService, BusService (route matching), BookingService (validation + rules)
    exception/  BusBookingException + Validation, Authentication, NotFound, SeatUnavailable, DuplicateAccount, Database
    web/        ApiHandler (REST), StaticHandler;  web/index.html = whole UI

## REST API
    POST /api/register | /api/login      GET /api/cities | /api/network (public)      GET /api/me
    GET  /api/buses?from=&to=&date=      GET /api/buses/{id}?from=&to=&date=
    POST /api/bookings {busId,date,from,to,seats[],passengers[{name,age,gender}],contactPhone,contactEmail}
    GET  /api/bookings                   DELETE /api/bookings/{id}
