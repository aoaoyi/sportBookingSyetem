# SportBooking – Campus Sports Facility Booking Website

SWE306 group project. Users browse facilities, book time slots (with optional equipment), pay and cancel;
administrators manage facilities, time slots, equipment, bookings, announcements, FAQ and reviews.

Java EE (Servlet + JSP) · Hibernate 6.6 · Maven · Tomcat 10.1 · Java 21 · MySQL 8 · Bootstrap 5.3

---

## Getting started

1. **Database** – open `database/sportbooking.sql` in MySQL Workbench (in a *connected* tab) and run the whole script.
   It drops and re-creates the `sportbooking` database with all tables and sample data.
   Run it again whenever the script changes (e.g. after a `git pull` that touched it).
2. **Password** – in `src/main/resources/hibernate.cfg.xml` put your own MySQL user name and password.
   **Do not commit this file with your real password** (leave it unstaged in Git Staging).
3. **Eclipse** – import as *Existing Maven Project* (or right-click → Maven → Update Project).
   Maven downloads Hibernate and the MySQL driver automatically; nothing needs to go in `WEB-INF/lib`.
4. **Run** – Run on Server (Tomcat 10.1), then open the pages through their URLs, e.g.
   `http://localhost:8080/SportBooking/availability` or `http://localhost:8080/SportBooking/admin`.
   JSPs are inside `WEB-INF`, so they cannot be opened directly. After adding a new Servlet, restart Tomcat.

Sample accounts (password hashed with SHA-256 in the script):

| Role | Email | Password |
|---|---|---|
| Admin | `admin@xmu.edu.my` | `Admin@123` |
| User | `weiming.tan@xmu.edu.my` | `User@123` |

If Tomcat shows 404 for every page, look at the console: `Schema-validation: missing column ...` means the
database is older than the code – run `sportbooking.sql` again.

---

## Folder structure

```
sportBookingSyetem/
├── pom.xml                               Maven: dependencies (Hibernate, MySQL driver, Servlet/JSP API)
├── .gitignore                            files Git should not upload (target/, build/ ...)
├── database/
│   └── sportbooking.sql                  creates the database, tables and sample data
└── src/main/
    ├── java/com/sportbooking/
    │   ├── entity/                       Hibernate entities (one class = one table)
    │   ├── model/                        JavaBeans shown on the booking pages
    │   ├── dao/                          database access (Hibernate sessions + HQL)
    │   ├── servlet/                      user-side Servlets
    │   │   └── admin/                    admin Servlets (/admin/*)
    │   └── util/                         helpers (Hibernate start-up, session user, rules, HTML)
    ├── resources/
    │   └── hibernate.cfg.xml             database connection + list of entity classes
    └── webapp/
        ├── css/  js/  images/
        └── WEB-INF/
            ├── views/                    JSP pages
            │   └── admin/                admin JSP pages
            └── web.xml
```

## What each folder holds

| Folder | Purpose |
|---|---|
| `entity` | **Hibernate entities** mapped to the tables with annotations (`@Entity`, `@Table`, `@Column`, `@ManyToOne` ...). `Account` is the parent of `User` and `Admin` (JOINED inheritance). |
| `model` | **JavaBeans** used by the booking pages (Availability, Booking details, My Bookings). `BookingDAO` fills them from the entities. |
| `dao` | **Data Access Objects** – the only place that talks to the database. Each method opens a Hibernate `Session`, runs HQL in a `Transaction`, then closes it. |
| `servlet` | **Servlets** – receive the request, check the input, call a DAO, then forward to a JSP or redirect. |
| `util` | Helpers shared by many classes. |
| `resources` | `hibernate.cfg.xml` – URL, user, password and `hbm2ddl.auto=validate` (Hibernate only *checks* that the tables match the entities; the SQL script creates them). |
| `webapp/WEB-INF/views` | JSP pages. Inside `WEB-INF` so the browser can only reach them through a Servlet. |
| `target/`, `build/` (not uploaded) | Compiled output made by Maven / Eclipse. |

## Request flow

```
Browser ──► Servlet ──► DAO ──► Hibernate Session ──► MySQL
               │         │
               ▼         ▼
            JSP  ◄──  entity / model objects
```

`HibernateListener` builds the `SessionFactory` once when the website starts and closes it when it stops
(`HibernateUtil.getSessionFactory()` gives it to the DAOs): Configuration → SessionFactory → Session → Transaction.

---

## User side – Availability & Booking (member C)

### Servlets
| File | URL | Does |
|---|---|---|
| `AvailabilityServlet.java` | `GET /availability` | Facility + date picker and the time-slot grid |
| `BookingServlet.java` | `POST /book` | Checks the form and creates a **Pending** booking |
| `BookingDetailsServlet.java` | `GET /booking-details?id=` | Details of one booking with Pay / Cancel buttons |
| `PaymentServlet.java` | `POST /pay` | Simulated payment: Pending → **Confirmed** |
| `CancelBookingServlet.java` | `POST /cancel-booking` | Cancels a booking → **Cancelled** |
| `MyBookingsServlet.java` | `GET /my-bookings` | Upcoming and History lists |
| `BookingStatusScheduler.java` | (background) | Every minute: unpaid after 24 h → Cancelled; finished → **Completed** |

### DAO, model and pages
| File | Does |
|---|---|
| `dao/BookingDAO.java` | Reads facilities, slots and equipment; creates bookings in one transaction (the facility row is locked, so two users cannot book the same slot); pays; cancels; lists My Bookings; auto-updates statuses |
| `dao/BookingException.java` | Error with a message for the user, e.g. "slot has just been booked" |
| `model/Facility`, `TimeSlot`, `Equipment`, `Booking`, `BookedEquipment` | Data shown on the booking pages (payment deadline, cancel deadline, slot booked / passed ...) |
| `views/availability.jsp`, `booking-details.jsp`, `my-bookings.jsp` | The three booking pages |
| `css/booking.css` | Shared look: colours (`--brand`), buttons (`btn-brand`), slot grid, status badges |
| `js/booking.js` | Live total, quantity +/- buttons, form checks, confirm before Pay / Cancel |

### Booking status rules
| Status | Meaning | Slot blocked for others? |
|---|---|---|
| **Pending** (Awaiting payment) | Booked, not paid yet. Must pay within 24 h (or before start, if sooner). | Yes |
| **Confirmed** | Paid. Can be cancelled until 24 h before start. | Yes |
| **Completed** | Session has finished. | – |
| **Cancelled** | Not paid in time, or cancelled. Kept in history. | No |

---

## Admin side (member D)

All admin pages are under `/admin/*`. Forms open in Bootstrap pop-ups (modals); after saving, the page
redirects back with a success or error message (Post/Redirect/Get).

| URL | Servlet / JSP | Does |
|---|---|---|
| `/admin` | `AdminDashboardServlet` / `dashboard.jsp` | Usage chart (bookings per facility in a month, or one facility per day) and 8 tiles to the pages below |
| `/admin/facilities` | `AdminFacilityServlet` / `facilities.jsp` | Add, edit, delete facilities; mark available / unavailable |
| `/admin/categories` | `AdminCategoryServlet` / `categories.jsp` | Add, edit, delete categories (not while they still have facilities) |
| `/admin/timeslots` | `AdminTimeSlotServlet` / `timeslots.jsp` | Opening hours and slots of one facility; generate slots; gaps are shown and warned about |
| `/admin/equipment` | `AdminEquipmentServlet` / `equipment.jsp` | Add, edit, delete equipment; total stock; rented and loanable in a chosen date and time slot |
| `/admin/bookings` | `AdminBookingServlet` / `bookings.jsp` | All bookings with filters; change status (only allowed transitions) |
| `/admin/announcements` | `AdminAnnouncementServlet` / `announcements.jsp` | Announcements with a date range, general or for one facility |
| `/admin/faqs` | `AdminFaqServlet` / `faqs.jsp` | FAQ questions grouped by category |
| `/admin/reviews` | `AdminReviewServlet` / `reviews.jsp` | Read reviews, average rating per facility, delete inappropriate ones |

Shared code: `AdminBaseServlet` (flash messages, input checks), `AdminBaseDAO` (read / write in a transaction,
`UserError` for messages to the admin), `css/admin.css`, `js/admin.js` (chart, modal pre-fill, confirm, form checks).

**Admin status changes**

| From | Can change to |
|---|---|
| Pending | Confirmed (if not started), Cancelled |
| Confirmed | Cancelled, Completed (only after the session has started) |
| Cancelled | Confirmed or Pending (only if not started and the slots are still free; Pending restarts the 24 h payment time) |
| Completed | – |

**Equipment stock** – `equipment.quantity` is the total number owned. For a date and time slot,
*rented* = items in bookings (not cancelled) for that slot, *loanable* = quantity − rented.
`equipment.status` follows the stock: `available` while quantity > 0.

---

## Shared helpers (util)
| File | Does |
|---|---|
| `HibernateUtil.java` | Builds the single `SessionFactory` from `hibernate.cfg.xml` |
| `HibernateListener.java` | Starts / closes Hibernate together with the website |
| `SessionUser.java` | Reads the logged-in account (`userId`, `role`) from the session |
| `BookingRules.java` | Status names and rules: 24 h payment window, cancel until 24 h before start, 30 days ahead |
| `HtmlUtil.java` | Escapes text for HTML and formats money |

## Database tables

`accounts` (parent) · `users` · `admins` · `facility_categories` · `facilities` · `time_slots` · `equipment` ·
`bookings` · `booking_slots` · `booking_equipment` · `reviews` · `announcements` · `faqs`
– all created by `database/sportbooking.sql`.
