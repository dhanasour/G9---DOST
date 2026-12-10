(function () {
  "use strict";

  var section = document.getElementById("dashboard");
  if (!section) return;

  var searchInput = document.getElementById("dashboard-search");
  var searchNote = document.getElementById("dashboard-search-note");
  var navButtons = Array.from(document.querySelectorAll("[data-dash-target]"));
  var loaded = false;
  var searchTimer = 0;
  var requestId = 0;

  function el(tag, className, text) {
    var node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = text;
    return node;
  }

  function api(path, method) {
    return fetch(path, { method: method || "GET" }).then(function (response) {
      if (!response.ok) throw new Error("Request failed: " + response.status);
      return response.json();
    });
  }

  function currentQuery() {
    return searchInput.value.trim();
  }

  function load() {
    var id = ++requestId;
    return api("/api/dashboard?q=" + encodeURIComponent(currentQuery())).then(function (data) {
      if (id === requestId) render(data);
    }).catch(function () {
      searchNote.textContent = "The dashboard could not be loaded. Please try again.";
    });
  }

  function post(path) {
    var id = ++requestId;
    return api(path + "?q=" + encodeURIComponent(currentQuery()), "POST").then(function (data) {
      if (id === requestId) render(data);
    }).catch(function () {
      searchNote.textContent = "That action could not be completed. Please try again.";
    });
  }

  function bar(kind, percent, label) {
    var track = el("div", "dash-bar dash-bar-" + kind);
    track.setAttribute("role", "progressbar");
    track.setAttribute("aria-valuemin", "0");
    track.setAttribute("aria-valuemax", "100");
    track.setAttribute("aria-valuenow", String(percent));
    track.setAttribute("aria-label", label);
    var fill = el("span");
    fill.style.width = percent + "%";
    track.append(fill);
    return track;
  }

  function empty(list, message) {
    list.append(el("li", "dash-empty", message));
  }

  function render(data) {
    var q = data.query;
    document.getElementById("dashboard-title").textContent = data.course.title;

    var total = data.summary.modulesTotal;
    searchNote.textContent = q
      ? data.modules.length + " of " + total + " modules, " + data.announcements.length + " announcements, and "
        + data.activities.length + " activities match “" + q + "”."
      : "";

    renderModules(data.modules, q);
    renderIndicators(data.summary);
    renderGrades(data.grades, data.summary);
    renderAnnouncements(data.announcements);
    renderActivities(data.activities);
    renderStatus(data.status, data.summary);
  }

  function renderModules(modules, q) {
    var list = document.getElementById("dash-modules");
    list.replaceChildren();
    if (modules.length === 0) {
      empty(list, q ? "No modules match your search." : "No modules available.");
      return;
    }
    modules.forEach(function (m) {
      var card = el("li", "dash-module");
      card.dataset.moduleId = m.id;

      var thumb = el("div", "dash-thumb");
      var img = document.createElement("img");
      img.src = m.image;
      img.alt = m.imageAlt;
      img.loading = "lazy";
      thumb.append(img);
      thumb.append(el("span", "dash-percent", m.completion + "%"));

      var body = el("div", "dash-module-body");
      body.append(el("h4", null, m.title));
      body.append(el("p", "dash-module-sub", m.subtitle));
      body.append(bar("progress", m.completion, m.title + " completion"));
      body.append(el("p", "dash-module-meta", m.lessonsDone + " of " + m.lessonsTotal + " lessons · " + m.masteryLevel));
      body.append(el("p", "dash-module-next", m.nextLesson ? "Next: " + m.nextLesson : "All lessons completed"));

      var actions = el("div", "dash-actions");
      var go = el("button", "dash-btn dash-btn-primary", m.state === "completed" ? "Completed" : m.state === "not-started" ? "Start" : "Continue");
      go.type = "button";
      go.disabled = m.state === "completed";
      go.addEventListener("click", function () {
        post("/api/modules/" + encodeURIComponent(m.id) + "/advance");
      });
      actions.append(go);

      if (m.lessonsDone > 0) {
        var restart = el("button", "dash-btn", "Restart");
        restart.type = "button";
        restart.addEventListener("click", function () {
          post("/api/modules/" + encodeURIComponent(m.id) + "/reset");
        });
        actions.append(restart);
      }
      var open = el("a", "dash-btn", "Learn more");
      open.href = m.url;
      open.target = "_blank";
      open.rel = "noopener noreferrer";
      actions.append(open);

      body.append(actions);
      card.append(thumb, body);
      list.append(card);
    });
  }

  function indicator(title, percent, caption, kind) {
    var box = el("div", "dash-indicator");
    var head = el("div", "dash-indicator-head");
    head.append(el("p", "dash-indicator-title", title), el("p", "dash-indicator-value", percent + "%"));
    box.append(head, bar(kind, percent, title), el("p", "dash-indicator-caption", caption));
    return box;
  }

  function renderIndicators(s) {
    var wrap = document.getElementById("dash-indicators");
    wrap.replaceChildren();
    wrap.append(
      indicator("Course progress", s.progress, s.lessonsDone + " of " + s.lessonsTotal + " lessons · " + s.modulesDone + " of " + s.modulesTotal + " modules complete", "progress"),
      indicator("Mastery", s.mastery, "Level: " + s.masteryLevel + " · average quiz score", "mastery")
    );
  }

  function renderGrades(grades, s) {
    var body = document.getElementById("dash-grades");
    body.replaceChildren();
    if (grades.length === 0) {
      var row = el("tr");
      var cell = el("td", "dash-empty", "No grades match your search.");
      cell.colSpan = 5;
      row.append(cell);
      body.append(row);
      return;
    }
    grades.forEach(function (g) {
      var row = el("tr");
      row.append(
        el("th", null, g.module),
        el("td", null, g.assessments),
        el("td", null, g.average === null ? "—" : g.average + "%"),
        el("td", null, g.highest === null ? "—" : g.highest + "%")
      );
      var remark = el("td");
      var pill = el("span", "dash-pill " + (g.remark === "Passing" ? "is-good" : g.remark === "Needs review" ? "is-warn" : ""), g.remark);
      remark.append(pill);
      row.append(remark);
      body.append(row);
    });
    var foot = el("tr", "dash-total");
    foot.append(el("th", null, "Overall average"), el("td", null, ""), el("td", null, s.average + "%"), el("td", null, ""),
      el("td", null, "Passing mark " + s.passingScore + "%"));
    body.append(foot);
  }

  function renderAnnouncements(items) {
    var list = document.getElementById("dash-announcements");
    list.replaceChildren();
    if (items.length === 0) return empty(list, "No announcements match your search.");
    items.forEach(function (a) {
      var li = el("li", "dash-item");
      li.append(el("p", "news-meta", a.tag), el("h4", null, a.title), el("p", "dash-item-text", a.body), el("p", "dash-item-date", a.date));
      list.append(li);
    });
  }

  function renderActivities(items) {
    var list = document.getElementById("dash-activities");
    list.replaceChildren();
    if (items.length === 0) return empty(list, "No activities match your search.");
    items.forEach(function (a) {
      var li = el("li", "dash-item");
      li.append(el("p", "news-meta", a.type + " · " + a.module), el("h4", null, a.title));
      var due = el("p", "dash-item-date");
      due.append(a.due + " · ");
      due.append(el("span", "dash-pill " + (a.done ? "is-good" : ""), a.done ? "Module complete" : a.dueLabel));
      li.append(due);
      list.append(li);
    });
  }

  function renderStatus(status, s) {
    var dl = document.getElementById("dash-status");
    dl.replaceChildren();
    [
      ["Enrollment", status.enrollment],
      ["Course status", status.courseStatus],
      ["Term", status.term],
      ["Last activity", status.lastActivity],
      ["Next milestone", status.nextMilestone],
      ["Certificate", status.certificate]
    ].forEach(function (pair) {
      var box = el("div", "dash-status-item");
      box.append(el("dt", null, pair[0]), el("dd", null, pair[1]));
      dl.append(box);
    });
  }

  // Sidebar navigation
  function setActive(targetId) {
    navButtons.forEach(function (b) {
      b.classList.toggle("is-active", b.dataset.dashTarget === targetId);
    });
  }

  navButtons.forEach(function (button) {
    button.addEventListener("click", function () {
      var target = document.getElementById(button.dataset.dashTarget);
      if (target) target.scrollIntoView({ block: "start" });
      setActive(button.dataset.dashTarget);
    });
  });

  if ("IntersectionObserver" in window) {
    var observer = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) setActive(entry.target.id);
      });
    }, { rootMargin: "-20% 0px -70% 0px" });
    navButtons.forEach(function (b) {
      var t = document.getElementById(b.dataset.dashTarget);
      if (t) observer.observe(t);
    });
  }

  searchInput.addEventListener("input", function () {
    window.clearTimeout(searchTimer);
    searchTimer = window.setTimeout(load, 150);
  });
  searchInput.addEventListener("keydown", function (event) {
    if (event.key === "Escape" && searchInput.value) {
      searchInput.value = "";
      load();
    }
  });

  // Load data when the dashboard is first shown (the site router toggles the hidden attribute).
  function ensureLoaded() {
    if (!section.hidden && !loaded) {
      loaded = true;
      load();
    }
  }
  new MutationObserver(ensureLoaded).observe(section, { attributes: true, attributeFilter: ["hidden"] });
  ensureLoaded();
})();
