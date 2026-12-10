package ph.gov.dost;

import ph.gov.dost.SiteContent.Agency;
import ph.gov.dost.SiteContent.Faq;
import ph.gov.dost.SiteContent.NavItem;
import ph.gov.dost.SiteContent.NewsItem;
import ph.gov.dost.SiteContent.Program;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Fills the markers in templates/index.html with markup generated from {@link SiteContent}. */
public final class HtmlRenderer {

    private static final String EXT = "target=\"_blank\" rel=\"noopener noreferrer\"";

    private final DashboardService dashboard;

    public HtmlRenderer(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    public String render(String template) {
        String html = template
                .replace("<!--@nav:main-->", nav(16))
                .replace("<!--@nav:mobile-->", nav(14))
                .replace("<!--@nav:footer-->", nav(14))
                .replace("<!--@programs-->", programs())
                .replace("<!--@news-->", news())
                .replace("<!--@faq-->", faq());
        for (Map.Entry<String, List<Agency>> group : SiteContent.AGENCIES.entrySet()) {
            html = html.replace("<!--@agencies:" + group.getKey() + "-->", agencies(group.getValue()))
                    .replace("{{count." + group.getKey() + "}}", String.valueOf(group.getValue().size()));
        }
        return html
                .replace("{{course.title}}", esc(dashboard.course().title()))
                .replace("{{course.description}}", esc(dashboard.course().description()));
    }

    public static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String nav(int indent) {
        String pad = " ".repeat(indent);
        return SiteContent.NAV.stream()
                .map((NavItem n) -> pad + "<li><a href=\"" + n.href() + "\">" + esc(n.label()) + "</a></li>")
                .collect(Collectors.joining("\n"));
    }

    private static String programs() {
        return SiteContent.PROGRAMS.stream().map(HtmlRenderer::program).collect(Collectors.joining("\n"));
    }

    private static String program(Program p) {
        return """
                              <li class="program-card" id="%s" data-keywords="%s">
                                <a class="program-card-link" href="%s" %s>
                                <div class="program-top">
                                  <span class="program-icon" aria-hidden="true">
                                    <svg viewBox="0 0 24 24">%s</svg>
                                  </span>
                                  <span class="audience">%s</span>
                                </div>
                                <h3>%s</h3>
                                <p class="program-short">%s</p>
                                <p class="program-description">%s</p>
                                <span class="program-learn-more">Learn more <span aria-hidden="true">→</span></span>
                                </a>
                              </li>""".formatted(p.id(), esc(p.keywords()), p.url(), EXT, p.iconPaths(),
                esc(p.audience()), esc(p.title()), esc(p.shortName()), esc(p.description()))
                .indent(14).stripTrailing();
    }

    private static String agencies(List<Agency> list) {
        return list.stream().map(HtmlRenderer::agency).collect(Collectors.joining("\n"));
    }

    private static String agency(Agency a) {
        String body = "<h3>" + esc(a.code()) + "</h3><p class=\"agency-name\">" + esc(a.fullName())
                + "</p><p class=\"agency-focus\">" + esc(a.focus()) + "</p>";
        if (a.url() == null) {
            return "                  <li class=\"agency-card\">" + body + "</li>";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("                  <li class=\"agency-card agency-card-linked")
                .append(a.relatedUrl() != null ? " agency-card-with-related" : "").append("\">\n");
        sb.append("                    <a class=\"agency-card-link\" href=\"").append(a.url()).append("\" ").append(EXT).append(">\n");
        sb.append("                      ").append(body).append('\n');
        sb.append("                      <span class=\"agency-visit\">Visit website <span aria-hidden=\"true\">→</span></span>\n");
        sb.append("                    </a>\n");
        if (a.relatedUrl() != null) {
            sb.append("                    <a class=\"agency-related-link\" href=\"").append(a.relatedUrl()).append("\" ")
                    .append(EXT).append(">").append(esc(a.relatedLabel()))
                    .append(" <span aria-hidden=\"true\">→</span></a>\n");
        }
        sb.append("                  </li>");
        return sb.toString();
    }

    private static String news() {
        List<NewsItem> items = SiteContent.NEWS;
        StringBuilder sb = new StringBuilder();
        sb.append("              <article class=\"news-featured\">\n");
        sb.append(newsBody(items.get(0), 16));
        sb.append("              </article>\n");
        sb.append("              <div class=\"news-list\">\n");
        for (NewsItem item : items.subList(1, items.size())) {
            sb.append("                <article class=\"news-item\">\n");
            sb.append(newsBody(item, 18));
            sb.append("                </article>\n");
        }
        sb.append("              </div>");
        return sb.toString();
    }

    private static String newsBody(NewsItem n, int indent) {
        String p = " ".repeat(indent);
        return p + "<a class=\"news-image\" href=\"" + n.url() + "\" " + EXT + ">\n"
                + p + "  <img src=\"" + n.image() + "\" alt=\"" + esc(n.imageAlt()) + "\" loading=\"lazy\">\n"
                + p + "</a>\n"
                + p + "<a class=\"news-copy news-copy-link\" href=\"" + n.url() + "\" " + EXT + ">\n"
                + p + "  <p class=\"news-meta\">" + esc(n.category()) + " <span>· " + esc(n.date()) + "</span></p>\n"
                + p + "  <h3>" + esc(n.title()) + "</h3>\n"
                + p + "  <p>" + esc(n.summary()) + "</p>\n"
                + p + "</a>\n";
    }

    private static String faq() {
        return SiteContent.FAQS.stream().map((Faq f) -> """
                                <details>
                                  <summary>%s</summary>
                                  <p>%s</p>
                                </details>""".formatted(esc(f.question()), esc(f.answer())).indent(16).stripTrailing())
                .collect(Collectors.joining("\n"));
    }
}
