package ph.gov.dost;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;

/** Course dashboard logic: modules, progress, mastery, grades, announcements, activities and status. */
public final class DashboardService {

    private static final ZoneId MANILA = ZoneId.of("Asia/Manila");
    private static final int PASSING_SCORE = 75;

    public record Course(String code, String title, String description, String term) {}

    public record Lesson(String title, int score) {}

    public record Module(String id, String title, String subtitle, String image, String imageAlt,
                         String url, List<Lesson> lessons) {}

    public record Announcement(String title, String date, String tag, String body) {}

    public record Activity(String title, String type, String moduleId, int daysFromNow) {}

    private final Course course = new Course("DOST-101", "DOST Public Services Orientation",
            "A guided course through the scholarships, grants, enterprise assistance and public services offered by the Department of Science and Technology.",
            "AY 2026–2027");

    private final List<Module> modules = List.of(
            new Module("program-scholarships", "S&T Scholarships", "DOST-SEI",
                    "public/images/news-scholars.png", "Students looking at a robotics project at a science exhibit",
                    "https://www.science-scholarships.ph",
                    List.of(new Lesson("Eligibility and priority courses", 92), new Lesson("Qualifying exam overview", 88),
                            new Lesson("Application requirements", 95), new Lesson("Benefits and allowances", 85),
                            new Lesson("Maintaining your scholarship", 90))),
            new Module("program-setup", "SETUP", "Small Enterprise Technology Upgrading Program",
                    "public/images/news-msme.png", "Worker operating stainless steel food packaging equipment",
                    "https://ncr.dost.gov.ph/small-enterprise-technology-upgrading-program/",
                    List.of(new Lesson("What SETUP offers", 84), new Lesson("Eligible enterprises", 78),
                            new Lesson("Preparing a project proposal", 88), new Lesson("Equipment and consultancy", 82))),
            new Module("program-gia", "Grants-in-Aid", "Research funding",
                    "public/images/hero-lab.png", "Researchers working in a science laboratory",
                    "https://www.dost.gov.ph/13-services/640-application-to-the-grants-in-aid-program.html",
                    List.of(new Lesson("Research priorities", 90), new Lesson("Proposal basics", 86),
                            new Lesson("Funding and reporting", 80), new Lesson("Project monitoring", 88))),
            new Module("program-balik", "Balik Scientist Program", "Return of Filipino experts",
                    "public/images/dost-office.png", "DOST main office building",
                    "https://bsp.dost.gov.ph",
                    List.of(new Lesson("Program tracks", 91), new Lesson("Who can participate", 87),
                            new Lesson("Host institutions", 83), new Lesson("Incentives and obligations", 89))),
            new Module("program-cest", "CEST", "Community Empowerment thru Science & Technology",
                    "public/images/news-weather.png", "Weather radar dome on a green hill under storm clouds",
                    "https://pia.gov.ph/news/dost-broadens-technology-access-builds-innovation-driven-communities/",
                    List.of(new Lesson("Community needs assessment", 86), new Lesson("Livelihood technologies", 90),
                            new Lesson("Disaster resilience", 82), new Lesson("Sustaining projects", 85))),
            new Module("program-testing", "Testing & Calibration", "Regional Standards and Testing Laboratories",
                    "public/images/dost-logo.png", "DOST seal",
                    "https://region1.dost.gov.ph/testing-and-calibration/",
                    List.of(new Lesson("RSTL services", 79), new Lesson("Sample submission", 85),
                            new Lesson("Calibration basics", 81), new Lesson("Reading test reports", 88))));

    private final List<Activity> activities = List.of(
            new Activity("Quiz: Scholarship requirements", "Quiz", "program-scholarships", 2),
            new Activity("Assignment: SETUP proposal outline", "Assignment", "program-setup", 5),
            new Activity("Live session: Grants-in-Aid Q&A", "Live session", "program-gia", 9),
            new Activity("Reading: Balik Scientist program tracks", "Reading", "program-balik", 12),
            new Activity("Quiz: Community project planning", "Quiz", "program-cest", 16),
            new Activity("Lab visit briefing: RSTL services", "Briefing", "program-testing", 21));

    private final ProgressStore store;

    public DashboardService(ProgressStore store) {
        this.store = store;
    }

    /** Starting progress used the first time the application runs. */
    public static Map<String, Integer> seedProgress() {
        Map<String, Integer> seed = new LinkedHashMap<>();
        seed.put("program-scholarships", 4);
        seed.put("program-setup", 2);
        seed.put("program-gia", 1);
        seed.put("program-balik", 0);
        seed.put("program-cest", 3);
        seed.put("program-testing", 0);
        return seed;
    }

    public Course course() {
        return course;
    }

    private Module module(String id) {
        return modules.stream().filter(m -> m.id().equals(id)).findFirst()
                .orElseThrow(() -> new NoSuchElementException("Unknown module: " + id));
    }

    /** Marks the next lesson of a module as completed ("Continue"). */
    public Map<String, Object> advance(String moduleId, String query) {
        Module m = module(moduleId);
        int done = store.completed(moduleId);
        if (done < m.lessons().size()) {
            store.set(moduleId, done + 1);
        }
        return snapshot(query);
    }

    /** Clears a module's progress ("Restart"). */
    public Map<String, Object> reset(String moduleId, String query) {
        module(moduleId);
        store.set(moduleId, 0);
        return snapshot(query);
    }

    public Map<String, Object> snapshot(String rawQuery) {
        String q = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        LocalDate today = LocalDate.now(MANILA);

        int lessonsTotal = 0, lessonsDone = 0, modulesDone = 0, scoreSum = 0;
        List<Map<String, Object>> moduleRows = new ArrayList<>();
        List<Map<String, Object>> gradeRows = new ArrayList<>();

        for (Module m : modules) {
            int total = m.lessons().size();
            int done = Math.min(store.completed(m.id()), total);
            int moduleScoreSum = 0, best = 0;
            for (int i = 0; i < done; i++) {
                int s = m.lessons().get(i).score();
                moduleScoreSum += s;
                best = Math.max(best, s);
            }
            lessonsTotal += total;
            lessonsDone += done;
            scoreSum += moduleScoreSum;
            if (done == total) modulesDone++;

            int completion = Math.round(100f * done / total);
            int average = done == 0 ? 0 : Math.round((float) moduleScoreSum / done);
            String state = done == 0 ? "not-started" : done == total ? "completed" : "in-progress";

            boolean visible = q.isEmpty() || contains(q, m.title(), m.subtitle())
                    || m.lessons().stream().anyMatch(l -> contains(q, l.title()));
            if (!visible) continue;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.id());
            row.put("title", m.title());
            row.put("subtitle", m.subtitle());
            row.put("image", m.image());
            row.put("imageAlt", m.imageAlt());
            row.put("url", m.url());
            row.put("completion", completion);
            row.put("lessonsDone", done);
            row.put("lessonsTotal", total);
            row.put("mastery", average);
            row.put("masteryLevel", masteryLevel(done, average));
            row.put("state", state);
            row.put("nextLesson", done < total ? m.lessons().get(done).title() : null);
            moduleRows.add(row);

            Map<String, Object> grade = new LinkedHashMap<>();
            grade.put("module", m.title());
            grade.put("assessments", done + " of " + total);
            grade.put("average", done == 0 ? null : average);
            grade.put("highest", done == 0 ? null : best);
            grade.put("remark", done == 0 ? "No scores yet" : average >= PASSING_SCORE ? "Passing" : "Needs review");
            gradeRows.add(grade);
        }

        int overallAverage = lessonsDone == 0 ? 0 : Math.round((float) scoreSum / lessonsDone);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("progress", Math.round(100f * lessonsDone / lessonsTotal));
        summary.put("mastery", overallAverage);
        summary.put("masteryLevel", masteryLevel(lessonsDone, overallAverage));
        summary.put("average", overallAverage);
        summary.put("passingScore", PASSING_SCORE);
        summary.put("lessonsDone", lessonsDone);
        summary.put("lessonsTotal", lessonsTotal);
        summary.put("modulesDone", modulesDone);
        summary.put("modulesTotal", modules.size());

        List<Map<String, Object>> announcementRows = new ArrayList<>();
        for (Announcement a : announcements()) {
            if (q.isEmpty() || contains(q, a.title(), a.tag(), a.body())) {
                announcementRows.add(Map.of("title", a.title(), "date", a.date(), "tag", a.tag(), "body", a.body()));
            }
        }

        List<Map<String, Object>> activityRows = new ArrayList<>();
        DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);
        for (Activity a : activities) {
            Module m = module(a.moduleId());
            if (!q.isEmpty() && !contains(q, a.title(), a.type(), m.title())) continue;
            LocalDate due = today.plusDays(a.daysFromNow());
            boolean moduleDone = store.completed(m.id()) >= m.lessons().size();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("title", a.title());
            row.put("type", a.type());
            row.put("module", m.title());
            row.put("due", due.format(dayFmt));
            row.put("dueLabel", a.daysFromNow() == 0 ? "Due today" : a.daysFromNow() == 1 ? "Due tomorrow"
                    : "Due in " + a.daysFromNow() + " days");
            row.put("done", moduleDone);
            activityRows.add(row);
        }

        Instant last = store.lastActivity();
        long minutes = ChronoUnit.MINUTES.between(last, Instant.now());
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("enrollment", "Enrolled");
        status.put("courseStatus", modulesDone == modules.size() ? "Completed" : lessonsDone == 0 ? "Not started" : "In progress");
        status.put("term", course.term());
        status.put("lastActivity", minutes < 1 ? "Just now" : minutes < 60 ? minutes + " min ago"
                : minutes < 1440 ? (minutes / 60) + " h ago" : (minutes / 1440) + " d ago");
        status.put("nextMilestone", nextMilestone());
        status.put("certificate", modulesDone == modules.size() ? "Ready to claim" : "Complete all modules to unlock");

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("query", rawQuery == null ? "" : rawQuery.trim());
        out.put("course", Map.of("code", course.code(), "title", course.title(),
                "description", course.description(), "term", course.term()));
        out.put("summary", summary);
        out.put("modules", moduleRows);
        out.put("grades", gradeRows);
        out.put("announcements", announcementRows);
        out.put("activities", activityRows);
        out.put("status", status);
        return out;
    }

    private String nextMilestone() {
        for (Module m : modules) {
            int done = store.completed(m.id());
            if (done < m.lessons().size()) {
                return m.title() + ": " + m.lessons().get(done).title();
            }
        }
        return "All modules completed";
    }

    private List<Announcement> announcements() {
        List<Announcement> list = new ArrayList<>();
        list.add(new Announcement("Module quizzes are open for all six modules", "March 4, 2026", "Course",
                "Complete each lesson in order to unlock its quiz. A score of " + PASSING_SCORE + " or higher is a passing mark."));
        for (SiteContent.NewsItem n : SiteContent.NEWS) {
            list.add(new Announcement(n.title(), n.date(), n.category(), n.summary()));
        }
        return list;
    }

    private static String masteryLevel(int lessonsDone, int average) {
        if (lessonsDone == 0) return "Not started";
        if (average >= 90) return "Mastered";
        if (average >= 80) return "Proficient";
        if (average >= PASSING_SCORE) return "Developing";
        return "Needs review";
    }

    private static boolean contains(String q, String... fields) {
        for (String f : fields) {
            if (f != null && f.toLowerCase(Locale.ROOT).contains(q)) return true;
        }
        return false;
    }
}
