# DOST website — Java application

The existing DOST site (same HTML, CSS, images and content) now runs on a Java server.

## Run
Requires JDK 17+ (no Maven/Gradle or other dependencies).

    ./run.sh            # http://localhost:8080   (PORT=9090 ./run.sh to change)

## What is where
- `templates/index.html` – the original page; data-driven parts are filled in by Java.
- `styles.css`, `public/` – original styling and images (dashboard styles appended at the end).
- `dashboard.js` – dashboard behaviour (calls the Java API).
- `src/main/java/ph/gov/dost/`
  - `SiteContent` – programs, agencies, news, FAQ, navigation
  - `HtmlRenderer` – renders that content into the template (output matches the original markup)
  - `DashboardService`, `ProgressStore` – course modules, progress, mastery, grades, announcements, activities, status; progress saved in `data/progress.properties`
  - `App` – HTTP server and JSON API (`/api/search`, `/api/dashboard`, `POST /api/modules/{id}/advance|reset`)
