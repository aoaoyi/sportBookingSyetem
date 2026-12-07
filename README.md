# SportBooking – Booking module (member C)

Campus Sports Facility Booking Website, SWE306 group project.
This part covers **Availability & Booking**, **payment**, **My Bookings** and **cancellation**.

Java EE (Servlet + JSP) · Tomcat 10.1 · Java 21 · MySQL · Bootstrap 5.3

---

## Folder structure

```
SportBooking/
├── .settings/  .project  .classpath      Eclipse project settings
├── .gitignore                            files Git should not upload
└── src/main/
    ├── java/com/sportbooking/            Java code (.java)
    │   ├── model/
    │   ├── dao/
    │   ├── servlet/
    │   └── util/
    └── webapp/                           everything the browser receives
        ├── css/
        ├── js/
        ├── images/
        └── WEB-INF/
            ├── views/
            ├── lib/
            └── web.xml
```

## What each folder holds

| Folder | File type | Purpose |
|---|---|---|
| `src/main/java/com/sportbooking/model` | `.java` | **JavaBeans** – classes that only hold data (one object = one row of a table). Passed between DAO, Servlet and JSP. |
| `src/main/java/com/sportbooking/dao` | `.java` | **Data Access Objects** – the only place that talks to MySQL. All SQL lives here. |
| `src/main/java/com/sportbooking/servlet` | `.java` | **Servlets** – receive browser requests, check input, call the DAO, then show a JSP or redirect. |
| `src/main/java/com/sportbooking/util` | `.java` | **Helpers** shared by many classes (database connection, session, business rules, HTML escaping). |
| `src/main/webapp/css` | `.css` | Page styling. |
| `src/main/webapp/js` | `.js` | Browser-side JavaScript (live total, input checks, confirm dialogs). |
| `src/main/webapp/images` | `.jpg` `.png` | Pictures used by pages. |
| `src/main/webapp/WEB-INF/views` | `.jsp` | **Pages** (HTML + Java). Inside `WEB-INF` so the browser cannot open them directly – they are only shown through a Servlet. |
| `src/main/webapp/WEB-INF/lib` | `.jar` | Third-party libraries, e.g. the MySQL JDBC driver `mysql-connector-j-x.x.x.jar`. |
| `src/main/webapp/WEB-INF` | `web.xml` | Website configuration (session timeout). |
| `.settings`, `.project`, `.classpath` | Eclipse files | Let Eclipse open the project as a Dynamic Web Project with Java 21 and Tomcat 10.1. |
| `build/` (not uploaded) | `.class` | Compiled code made by Eclipse; ignored by Git. |

## Request flow

```
Browser ──► servlet (Servlet) ──► dao (BookingDAO) ──► MySQL
                 │                          │
                 ▼                          ▼
        WEB-INF/views (JSP)  ◄──  model objects (Booking, TimeSlot ...)
```

## Every file

### model – data classes
| File | Holds |
|---|---|
| `Facility.java` | A facility: name, location, capacity, rate per hour, opening hours, status |
| `TimeSlot.java` | A time slot, plus whether it is booked / passed on the chosen date |
| `Equipment.java` | A rentable item (racket, ball …) and its fee |
| `Booking.java` | A booking with its slots and equipment; works out payment deadline, cancel deadline, start/end time |
| `BookedEquipment.java` | One equipment line in a booking (item × quantity) |

### dao – database
| File | Does |
|---|---|
| `BookingDAO.java` | Reads facilities, slots and equipment; creates bookings in one transaction (double-booking prevention); pays; cancels; lists My Bookings; auto-updates statuses |
| `BookingException.java` | Error with a message for the user, e.g. "slot has just been booked" |

### servlet – servlets
| File | URL | Does |
|---|---|---|
| `AvailabilityServlet.java` | `GET /availability` | Facility + date picker and the time-slot grid |
| `BookingServlet.java` | `POST /book` | Checks the form and creates a **Pending** booking |
| `BookingDetailsServlet.java` | `GET /booking-details?id=` | Details of one booking with Pay / Cancel buttons |
| `PaymentServlet.java` | `POST /pay` | Simulated payment: Pending → **Confirmed** |
| `CancelBookingServlet.java` | `POST /cancel-booking` | Cancels a booking → **Cancelled** |
| `MyBookingsServlet.java` | `GET /my-bookings` | Upcoming and History lists |
| `BookingStatusScheduler.java` | (background) | Every minute: unpaid after 24 h → Cancelled; finished → **Completed** |

### util – helpers
| File | Does |
|---|---|
| `DBUtil.java` | Opens the MySQL connection (change the password here) |
| `SessionUser.java` | Reads the logged-in user (`userId`, `role`) from the session |
| `BookingRules.java` | Status names and rules: 24 h payment window, cancel until 24 h before start, 30 days ahead |
| `HtmlUtil.java` | Escapes text for HTML and formats money |

### webapp – pages and resources
| File | Does |
|---|---|
| `WEB-INF/views/availability.jsp` | Availability & Booking page |
| `WEB-INF/views/booking-details.jsp` | Booking details / payment page |
| `WEB-INF/views/my-bookings.jsp` | My Bookings page |
| `css/booking.css` | Styles for the three pages (slot grid colours, summary card, phone layout) |
| `js/booking.js` | Live summary and total, quantity +/- buttons, form checks, confirm before Pay / Cancel |

## Booking status rules

| Status | Meaning | Slot blocked for others? |
|---|---|---|
| **Pending** (Awaiting payment) | Booked, not paid yet. Must pay within 24 h (or before start, if sooner). | Yes |
| **Confirmed** | Paid. Can be cancelled until 24 h before start. | Yes |
| **Completed** | Session has finished. | – |
| **Cancelled** | Not paid in time, or cancelled by the user. Kept in history. | No |

## Database tables used

`facilities`, `time_slots`, `equipment`, `bookings` (needs `status` incl. `'Pending'`, `created_at`, `paid_at`),
`booking_slots`, `booking_equipment` – created by member B's SQL script.
