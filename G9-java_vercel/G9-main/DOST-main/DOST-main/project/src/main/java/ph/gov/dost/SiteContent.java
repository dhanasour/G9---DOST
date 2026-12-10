package ph.gov.dost;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Content of the DOST public website (programs, agencies, news, FAQ, navigation).
 * Text is stored unescaped; {@link HtmlRenderer} escapes it when producing markup.
 */
public final class SiteContent {

    public record NavItem(String label, String href) {}

    public record Program(String id, String title, String shortName, String description,
                          String audience, String keywords, String url, String iconPaths) {
        /** Case-insensitive match against the card text and keywords (same rule the old script used). */
        public boolean matches(String query) {
            String haystack = (title + " " + shortName + " " + description + " " + audience + " " + keywords)
                    .toLowerCase();
            return haystack.contains(query.toLowerCase());
        }
    }

    public record Agency(String code, String fullName, String focus, String url,
                         String relatedLabel, String relatedUrl) {
        static Agency linked(String code, String fullName, String focus, String url) {
            return new Agency(code, fullName, focus, url, null, null);
        }
    }

    public record NewsItem(String category, String date, String title, String summary,
                           String url, String image, String imageAlt) {}

    public record Faq(String question, String answer) {}

    public static final List<NavItem> NAV = List.of(
            new NavItem("Home", "#top"),
            new NavItem("About", "#about"),
            new NavItem("Programs", "#programs"),
            new NavItem("Agencies", "#agencies"),
            new NavItem("News", "#news"),
            new NavItem("Dashboard", "#dashboard"),
            new NavItem("Contact", "#contact"));

    public static final List<Program> PROGRAMS = List.of(
            new Program("program-scholarships", "S&T Scholarships", "DOST-SEI",
                    "Undergraduate and graduate scholarships for talented Filipino students pursuing degrees in science, technology, engineering, and mathematics.",
                    "Students", "scholarship student college sei stem allowance exam",
                    "https://www.science-scholarships.ph",
                    "<path d=\"m2 9 10-5 10 5-10 5L2 9Z\"></path><path d=\"M6 11v5c3.5 3 8.5 3 12 0v-5M22 9v6\"></path>"),
            new Program("program-setup", "SETUP", "Small Enterprise Technology Upgrading Program",
                    "Helps micro, small, and medium enterprises adopt better technologies through equipment assistance, training, and consultancy.",
                    "MSMEs", "business msme enterprise equipment setup entrepreneur",
                    "https://ncr.dost.gov.ph/small-enterprise-technology-upgrading-program/",
                    "<path d=\"M3 21h18M5 21V7l7-4 7 4v14M9 21v-5h6v5M9 9h.01M15 9h.01\"></path>"),
            new Program("program-gia", "Grants-in-Aid", "Research funding",
                    "Funds research and development projects of universities, institutions, and researchers that address national priorities.",
                    "Researchers", "grant research funding r&d proposal university",
                    "https://www.dost.gov.ph/13-services/640-application-to-the-grants-in-aid-program.html",
                    "<path d=\"M9 3h6M10 3v6l-5.5 9.2A2 2 0 0 0 6.2 21h11.6a2 2 0 0 0 1.7-2.8L14 9V3M8 15h8\"></path>"),
            new Program("program-balik", "Balik Scientist Program", "Return of Filipino experts",
                    "Encourages Filipino scientists and technologists abroad to come home and share their expertise with local institutions.",
                    "Scientists abroad", "balik scientist abroad expert ofw return",
                    "https://bsp.dost.gov.ph",
                    "<path d=\"m2 16 20-5-7-3-3-6-2 1 1 6-5 2-3-3-2 1 2 5Z\"></path>"),
            new Program("program-cest", "CEST", "Community Empowerment thru Science & Technology",
                    "Brings science-based solutions on health, livelihood, education, and disaster resilience to underserved communities.",
                    "Communities", "community livelihood barangay cest rural disaster",
                    "https://pia.gov.ph/news/dost-broadens-technology-access-builds-innovation-driven-communities/",
                    "<path d=\"M12 21s-8-4.5-8-11a4.5 4.5 0 0 1 8-2.8A4.5 4.5 0 0 1 20 10c0 6.5-8 11-8 11Z\"></path><path d=\"M8 12h8M12 8v8\"></path>"),
            new Program("program-testing", "Testing & Calibration", "Regional Standards and Testing Laboratories",
                    "Accredited laboratory services for food, water, materials, and equipment calibration to help products meet quality standards.",
                    "Industry & public", "laboratory testing calibration water food quality rstl",
                    "https://region1.dost.gov.ph/testing-and-calibration/",
                    "<path d=\"M9 3h6M10 3v6l-5.5 9.2A2 2 0 0 0 6.2 21h11.6a2 2 0 0 0 1.7-2.8L14 9V3M8 15h8\"></path><path d=\"M12 12v.01\"></path>"));

    /** Agency tab key -> agencies, in display order. */
    public static final Map<String, List<Agency>> AGENCIES = new LinkedHashMap<>();
    static {
        AGENCIES.put("service", List.of(
                Agency.linked("DOST-PAGASA", "Philippine Atmospheric, Geophysical and Astronomical Services Administration", "Weather forecasts, typhoon warnings, and climate information", "https://www.pagasa.dost.gov.ph/"),
                Agency.linked("DOST-PHIVOLCS", "Philippine Institute of Volcanology and Seismology", "Earthquake, volcano, and tsunami monitoring and warnings", "https://www.phivolcs.dost.gov.ph/"),
                Agency.linked("DOST-SEI", "Science Education Institute", "Science scholarships and S&T education programs", "https://www.sei.dost.gov.ph/"),
                Agency.linked("DOST-STII", "Science and Technology Information Institute", "S&T information, libraries, and public communication", "https://stii.dost.gov.ph/"),
                Agency.linked("DOST-PSHSS", "Philippine Science High School System", "Specialized secondary education in science and math", "https://pshs.edu.ph/"),
                Agency.linked("DOST-TAPI", "Technology Application and Promotion Institute", "Commercialization and protection of Filipino inventions", "https://www.tapi.dost.gov.ph/")));
        AGENCIES.put("rnd", List.of(
                Agency.linked("DOST-ASTI", "Advanced Science and Technology Institute", "ICT, electronics, and data science research", "https://asti.dost.gov.ph/"),
                Agency.linked("DOST-FNRI", "Food and Nutrition Research Institute", "Food and nutrition research and national surveys", "https://www.fnri.dost.gov.ph/"),
                new Agency("DOST-FPRDI", "Forest Products Research and Development Institute", "Wood, bamboo, and forest-based product research", "https://fprdi.dost.gov.ph/", "FPRDI eLibrary", "https://elibrary.fprdi.dost.gov.ph/"),
                Agency.linked("DOST-ITDI", "Industrial Technology Development Institute", "Industrial technologies and national metrology", "https://itdi.dost.gov.ph/"),
                Agency.linked("DOST-MIRDC", "Metals Industry Research and Development Center", "Metals, engineering, and manufacturing support", "https://mirdc.dost.gov.ph/"),
                Agency.linked("DOST-PNRI", "Philippine Nuclear Research Institute", "Peaceful uses of nuclear science and radiation safety", "https://pnri.dost.gov.ph/"),
                Agency.linked("DOST-PTRI", "Philippine Textile Research Institute", "Natural fibers and textile innovation", "https://ptri.dost.gov.ph/")));
        AGENCIES.put("councils", List.of(
                Agency.linked("DOST-PCAARRD", "Philippine Council for Agriculture, Aquatic and Natural Resources Research and Development", "Agriculture, fisheries, and natural resources R&D", "https://www.pcaarrd.dost.gov.ph/"),
                Agency.linked("DOST-PCHRD", "Philippine Council for Health Research and Development", "Health research and development", "https://www.pchrd.dost.gov.ph/"),
                Agency.linked("DOST-PCIEERD", "Philippine Council for Industry, Energy and Emerging Technology Research and Development", "Industry, energy, and emerging technology R&D", "https://pcieerd.dost.gov.ph/")));
        AGENCIES.put("advisory", List.of(
                new Agency("DOST-NAST PHL", "National Academy of Science and Technology", "Recognizes outstanding scientists and advises government", null, null, null),
                Agency.linked("DOST-NRCP", "National Research Council of the Philippines", "Basic research and a national network of researchers", "https://nrcp.dost.gov.ph/")));
    }

    /** First item is the featured story; the rest go in the side list. */
    public static final List<NewsItem> NEWS = List.of(
            new NewsItem("Scholarships", "March 2, 2026",
                    "Applications open for the S&T undergraduate scholarship exam",
                    "Graduating senior high school students in STEM and other strands may now apply for the annual scholarship qualifying examination.",
                    "https://www.science-scholarships.ph", "public/images/news-scholars.png",
                    "Students looking at a robotics project at a science exhibit"),
            new NewsItem("Disaster Resilience", "February 24, 2026",
                    "New radar station strengthens early warning in Eastern Visayas",
                    "The additional Doppler radar improves rainfall and typhoon monitoring for communities along the Pacific seaboard.",
                    "https://pia.gov.ph/news/dost-expands-real-time-weather-monitoring-in-eastern-visayas/",
                    "public/images/news-weather.png",
                    "Weather radar dome on a green hill under storm clouds"),
            new NewsItem("MSMEs", "February 15, 2026",
                    "Local food processors upgrade equipment through SETUP",
                    "Small enterprises in the region report higher output and better product quality after adopting new packaging technology.",
                    "https://ncr.dost.gov.ph/small-enterprise-technology-upgrading-program/",
                    "public/images/news-msme.png",
                    "Worker operating stainless steel food packaging equipment"));

    public static final List<Faq> FAQS = List.of(
            new Faq("Who can apply for a DOST scholarship?",
                    "Filipino students with good academic standing who plan to take a priority S&T course may take the qualifying exam. Requirements and income criteria are announced by DOST-SEI each year."),
            new Faq("How do small businesses avail of SETUP?",
                    "Interested MSMEs may visit or contact the DOST Provincial S&T Office in their area. Staff will assess the business needs and help prepare a project proposal."),
            new Faq("Where can I get official weather and earthquake updates?",
                    "Weather bulletins are issued by DOST-PAGASA, while earthquake and volcano advisories come from DOST-PHIVOLCS. Always rely on their official channels during emergencies."),
            new Faq("Can I request laboratory testing as a private individual?",
                    "Yes. Regional Standards and Testing Laboratories accept samples from individuals and companies. Fees and turnaround times depend on the test requested."));

    private SiteContent() {}
}
