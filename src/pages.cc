#include "src/pages.h"

#include <cctype>

namespace {

// ---------------------------------------------------------------------------
// Small helpers.

// Escapes text for HTML text and attribute values.
std::string Escape(const std::string& text) {
  std::string out;
  out.reserve(text.size());
  for (const char c : text) {
    switch (c) {
      case '&':
        out += "&amp;";
        break;
      case '<':
        out += "&lt;";
        break;
      case '>':
        out += "&gt;";
        break;
      case '"':
        out += "&quot;";
        break;
      case '\'':
        out += "&#39;";
        break;
      default:
        out += c;
    }
  }
  return out;
}

// Letter shown in a round badge. Non-ASCII names get a neutral dot.
std::string Initial(const std::string& name) {
  if (name.empty() || static_cast<unsigned char>(name[0]) >= 0x80) {
    return "\xE2\x80\xA2";  // U+2022 BULLET
  }
  return std::string(1, static_cast<char>(std::toupper(name[0])));
}

// Line icons on a 24 x 24 grid, drawn with the current text colour.
std::string Icon(const std::string& name) {
  std::string body;
  if (name == "home") {
    body = R"(<path d="M3.5 11 12 4l8.5 7"/><path d="M6 9.5V20h12V9.5"/><path d="M10 20v-5h4v5"/>)";
  } else if (name == "star") {
    body = R"(<path d="m12 3.6 2.6 5.3 5.8.8-4.2 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8-4.2-4.1 5.8-.8z"/>)";
  } else if (name == "clock") {
    body = R"(<circle cx="12" cy="12" r="8.5"/><path d="M12 7.5V12l3 2"/>)";
  } else if (name == "download") {
    body = R"(<path d="M12 4v11"/><path d="m7.5 10.5 4.5 4.5 4.5-4.5"/><path d="M5 19.5h14"/>)";
  } else if (name == "sliders") {
    body = R"(<path d="M4 7h9M17 7h3M4 17h3M11 17h9"/><circle cx="15" cy="7" r="2"/><circle cx="9" cy="17" r="2"/>)";
  } else if (name == "search") {
    body = R"(<circle cx="11" cy="11" r="6.5"/><path d="m20 20-4.2-4.2"/>)";
  } else if (name == "trash") {
    body = R"(<path d="M4.5 7h15"/><path d="M9.5 7V4.8h5V7"/><path d="m6.5 7 1 12.5h9l1-12.5"/>)";
  } else if (name == "folder") {
    body = R"(<path d="M3.5 7.5a2 2 0 0 1 2-2h4l2 2.5h7a2 2 0 0 1 2 2V17a2 2 0 0 1-2 2h-13a2 2 0 0 1-2-2z"/>)";
  } else if (name == "file") {
    body = R"(<path d="M6.5 3.5h7l4 4v13h-11z"/><path d="M13.5 3.5v4h4"/>)";
  }
  return "<svg class=\"icon\" viewBox=\"0 0 24 24\" aria-hidden=\"true\" "
         "fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.8\" "
         "stroke-linecap=\"round\" stroke-linejoin=\"round\">" +
         body + "</svg>";
}

// The paw logo, on a 64 x 64 grid. assets/pawnet-256.png and
// tools/make_icon.py draw the same shapes; keep them in sync.
std::string PawSvg(const std::string& css_class) {
  return "<svg class=\"" + css_class +
         "\" viewBox=\"0 0 64 64\" aria-hidden=\"true\"><g fill=\"currentColor\">"
         "<ellipse cx=\"12\" cy=\"30\" rx=\"5.5\" ry=\"7\" transform=\"rotate(-20 12 30)\"/>"
         "<ellipse cx=\"25\" cy=\"16\" rx=\"5.5\" ry=\"7.5\" transform=\"rotate(-8 25 16)\"/>"
         "<ellipse cx=\"39\" cy=\"16\" rx=\"5.5\" ry=\"7.5\" transform=\"rotate(8 39 16)\"/>"
         "<ellipse cx=\"52\" cy=\"30\" rx=\"5.5\" ry=\"7\" transform=\"rotate(20 52 30)\"/>"
         "<ellipse cx=\"32\" cy=\"44\" rx=\"14\" ry=\"12\"/></g></svg>";
}

// The fox mascot: a round head with big ears, a cream mask and rosy cheeks.
// Its fur follows the accent colour.
std::string FoxSvg(const std::string& css_class) {
  return "<svg class=\"fox " + css_class +
         "\" viewBox=\"0 0 120 120\" role=\"img\" aria-label=\"PawNet's fox\">"
         // Ears.
         "<g class=\"fox-ears\">"
         "<path class=\"fox-fur\" d=\"M20 60 L27 12 Q28 9 31 11 L58 38 Z\"/>"
         "<path class=\"fox-fur\" d=\"M100 60 L93 12 Q92 9 89 11 L62 38 Z\"/>"
         "<path class=\"fox-inner\" d=\"M28 46 L31 21 L47 37 Z\"/>"
         "<path class=\"fox-inner\" d=\"M92 46 L89 21 L73 37 Z\"/>"
         "</g>"
         // Head and mask.
         "<path class=\"fox-fur\" d=\"M60 110 C43 110 15 87 13 61 C12 46 24 35 40 35 "
         "H80 C96 35 108 46 107 61 C105 87 77 110 60 110 Z\"/>"
         "<path class=\"fox-cream\" d=\"M13 61 C28 63 46 70 60 92 C74 70 92 63 107 61 "
         "C105 87 77 110 60 110 C43 110 15 87 13 61 Z\"/>"
         // Cheeks, eyes, nose.
         "<ellipse class=\"fox-blush\" cx=\"33\" cy=\"79\" rx=\"6.5\" ry=\"3.6\"/>"
         "<ellipse class=\"fox-blush\" cx=\"87\" cy=\"79\" rx=\"6.5\" ry=\"3.6\"/>"
         "<g class=\"fox-eyes\">"
         "<ellipse class=\"fox-dark\" cx=\"44\" cy=\"65\" rx=\"4.8\" ry=\"6.2\"/>"
         "<ellipse class=\"fox-dark\" cx=\"76\" cy=\"65\" rx=\"4.8\" ry=\"6.2\"/>"
         "<circle class=\"fox-cream\" cx=\"45.8\" cy=\"62.4\" r=\"1.7\"/>"
         "<circle class=\"fox-cream\" cx=\"77.8\" cy=\"62.4\" r=\"1.7\"/>"
         "</g>"
         "<ellipse class=\"fox-dark\" cx=\"60\" cy=\"95\" rx=\"6.2\" ry=\"4.4\"/>"
         "<path class=\"fox-mouth\" d=\"M54 101 Q57 104 60 101 Q63 104 66 101\"/>"
         "</svg>";
}

// The paw's shapes with single-quoted attributes, for use inside a CSS url().
std::string PawShapesForCss(const std::string& transform) {
  return "<g transform='" + transform + "'>"
         "<ellipse cx='12' cy='30' rx='5.5' ry='7' transform='rotate(-20 12 30)'/>"
         "<ellipse cx='25' cy='16' rx='5.5' ry='7.5' transform='rotate(-8 25 16)'/>"
         "<ellipse cx='39' cy='16' rx='5.5' ry='7.5' transform='rotate(8 39 16)'/>"
         "<ellipse cx='52' cy='30' rx='5.5' ry='7' transform='rotate(20 52 30)'/>"
         "<ellipse cx='32' cy='44' rx='14' ry='12'/></g>";
}

// ---------------------------------------------------------------------------
// Styles shared by every page.

const char kBaseStyle[] = R"CSS(
  :root {
    color-scheme: dark;
    --bg: #17141A;
    --text: #F4EEE8;
    --muted: #A89F99;
    --faint: #6F6761;
    --surface: rgba(255, 244, 236, 0.045);
    --surface-strong: rgba(255, 244, 236, 0.08);
    --border: rgba(255, 236, 224, 0.09);
    --border-strong: rgba(255, 236, 224, 0.16);
    --accent-soft: color-mix(in srgb, var(--accent) 18%, transparent);
    --accent-line: color-mix(in srgb, var(--accent) 55%, transparent);
    --on-accent: #1E1416;
    --danger: #F07A7A;
    --radius-lg: 22px;
    --radius: 16px;
    --radius-sm: 12px;
    --font: ui-rounded, "SF Pro Rounded", "Nunito", system-ui, -apple-system, "Segoe UI", sans-serif;
  }
  * { box-sizing: border-box; }
  html, body { margin: 0; min-height: 100%; }
  body {
    min-height: 100vh;
    font: 15px/1.5 var(--font);
    color: var(--text);
    background: var(--bg);
    -webkit-font-smoothing: antialiased;
  }
  a { color: inherit; }
  ::selection { background: var(--accent-soft); }

  /* The background comes from the settings; warm glows sit on top of it. */
  .backdrop { position: fixed; inset: 0; z-index: -1; }
  .backdrop::after {
    content: "";
    position: absolute;
    inset: 0;
    background:
      radial-gradient(55% 40% at 18% 0%, color-mix(in srgb, var(--accent) 17%, transparent), transparent 70%),
      radial-gradient(45% 35% at 100% 100%, rgba(255, 186, 120, 0.07), transparent 70%);
  }

  .icon { width: 20px; height: 20px; flex: none; }
  .paw { color: var(--accent); }

  /* The fox. */
  .fox-fur { fill: var(--accent); }
  .fox-inner { fill: #3A2A2E; opacity: 0.55; }
  .fox-cream { fill: #FFF2E6; }
  .fox-dark { fill: #2A1F24; }
  .fox-blush { fill: #FF8FA3; opacity: 0.4; }
  .fox-mouth { fill: none; stroke: #2A1F24; stroke-width: 2.2; stroke-linecap: round; }
  .fox-ears { transform-origin: 60px 40px; animation: ears 6s ease-in-out infinite; }
  .fox-eyes { transform-origin: 60px 65px; animation: blink 5s infinite; }
  @keyframes ears {
    0%, 86%, 100% { transform: none; }
    90% { transform: rotate(-3deg); }
    94% { transform: rotate(2deg); }
  }
  @keyframes blink {
    0%, 92%, 100% { transform: none; }
    95% { transform: scaleY(0.1); }
  }

  /* Buttons and form controls. */
  .button {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 10px 18px;
    font: inherit;
    font-weight: 600;
    color: var(--text);
    text-decoration: none;
    background: var(--surface-strong);
    border: 1px solid var(--border);
    border-radius: 999px;
    cursor: pointer;
    transition: background-color 0.15s, border-color 0.15s, transform 0.15s;
  }
  .button:hover { background: rgba(255, 244, 236, 0.12); border-color: var(--border-strong); }
  .button:active { transform: translateY(1px); }
  .button.primary { color: var(--on-accent); background: var(--accent); border-color: transparent; }
  .button.primary:hover { background: color-mix(in srgb, var(--accent) 88%, white); }
  .button.quiet { background: transparent; }
  .button.danger:hover { color: var(--danger); border-color: color-mix(in srgb, var(--danger) 50%, transparent); }
  .icon-button {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 36px;
    height: 36px;
    padding: 0;
    color: var(--muted);
    background: transparent;
    border: 1px solid transparent;
    border-radius: 50%;
    cursor: pointer;
  }
  .icon-button:hover { color: var(--danger); background: var(--surface-strong); }
  :focus-visible { outline: 2px solid var(--accent); outline-offset: 2px; }

  .input {
    width: 100%;
    padding: 11px 14px;
    font: inherit;
    color: var(--text);
    background: rgba(0, 0, 0, 0.22);
    border: 1px solid var(--border);
    border-radius: var(--radius-sm);
    outline: none;
    transition: border-color 0.15s, box-shadow 0.15s;
  }
  .input::placeholder { color: var(--faint); }
  .input:focus { border-color: var(--accent-line); box-shadow: 0 0 0 4px var(--accent-soft); }

  .notice {
    margin: 0 0 20px;
    padding: 12px 16px;
    border-radius: var(--radius-sm);
    background: var(--accent-soft);
    border: 1px solid var(--accent-line);
  }
  .notice.error {
    color: #FFD2D2;
    background: color-mix(in srgb, var(--danger) 14%, transparent);
    border-color: color-mix(in srgb, var(--danger) 50%, transparent);
  }

  .badge {
    width: 40px;
    height: 40px;
    flex: none;
    display: flex;
    align-items: center;
    justify-content: center;
    border-radius: 14px;
    font-weight: 700;
    color: var(--accent);
    background: var(--accent-soft);
  }

  @keyframes rise {
    from { opacity: 0; transform: translateY(10px); }
    to { opacity: 1; transform: none; }
  }
  @media (prefers-reduced-motion: reduce) {
    *, *::before, *::after { animation: none !important; transition: none !important; }
  }
)CSS";

// The shell of the settings, bookmarks, history and downloads pages: a sidebar
// and a content column. The sidebar becomes a top bar on narrow windows.
const char kShellStyle[] = R"CSS(
  .shell { display: grid; grid-template-columns: 240px minmax(0, 1fr); min-height: 100vh; }
  .sidebar {
    position: sticky;
    top: 0;
    height: 100vh;
    display: flex;
    flex-direction: column;
    gap: 6px;
    padding: 28px 16px;
    border-right: 1px solid var(--border);
    background: rgba(12, 10, 14, 0.35);
  }
  .brand {
    display: flex;
    align-items: center;
    gap: 10px;
    margin: 0 10px 22px;
    font-size: 20px;
    font-weight: 800;
    letter-spacing: -0.3px;
    text-decoration: none;
  }
  .brand .paw { width: 28px; height: 28px; }
  .nav-link {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 10px 14px;
    color: var(--muted);
    text-decoration: none;
    border-radius: var(--radius-sm);
    transition: background-color 0.15s, color 0.15s;
  }
  .nav-link:hover { color: var(--text); background: var(--surface); }
  .nav-link.active { color: var(--text); background: var(--accent-soft); }
  .nav-link.active .icon { color: var(--accent); }
  .sidebar-fox { margin-top: auto; display: flex; justify-content: center; opacity: 0.9; }
  .sidebar-fox .fox { width: 84px; height: 84px; }

  .content { width: min(760px, 100%); padding: 48px 40px 64px; animation: rise 0.4s ease-out both; }
  .page-head { margin-bottom: 28px; }
  .page-head h1 { margin: 0; font-size: 32px; font-weight: 800; letter-spacing: -0.6px; }
  .page-head p { margin: 6px 0 0; color: var(--muted); }

  .row-tools { display: flex; gap: 12px; align-items: center; margin-bottom: 18px; }
  .row-tools .search-field { position: relative; flex: 1; }
  .row-tools .search-field .icon { position: absolute; left: 14px; top: 50%; transform: translateY(-50%); color: var(--faint); }
  .row-tools .search-field .input { padding-left: 42px; border-radius: 999px; }

  .group-title { margin: 22px 4px 10px; font-size: 13px; font-weight: 700; color: var(--muted); text-transform: uppercase; letter-spacing: 0.06em; }
  .list { margin: 0; padding: 0; list-style: none; display: grid; gap: 8px; }
  .item {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 12px 12px 12px 14px;
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: var(--radius);
    transition: background-color 0.15s, border-color 0.15s;
  }
  .item[hidden] { display: none; }
  .item:hover { background: var(--surface-strong); border-color: var(--border-strong); }
  .item-text { min-width: 0; flex: 1; display: grid; gap: 2px; }
  .item-title { font-weight: 600; text-decoration: none; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  a.item-title:hover { color: var(--accent); }
  .item-sub { font-size: 13px; color: var(--muted); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .item-meta { font-size: 13px; color: var(--faint); white-space: nowrap; font-variant-numeric: tabular-nums; }
  .status {
    padding: 3px 10px;
    font-size: 12px;
    font-weight: 700;
    border-radius: 999px;
    color: var(--muted);
    background: var(--surface-strong);
    white-space: nowrap;
  }
  .status.saved { color: #9BE3B5; background: rgba(120, 220, 160, 0.12); }
  .status.failed, .status.cancelled { color: #FFB4B4; background: rgba(240, 122, 122, 0.12); }
  .status.downloading { color: var(--accent); background: var(--accent-soft); }
  .progress { height: 5px; margin-top: 6px; border-radius: 3px; background: var(--surface-strong); overflow: hidden; }
  .progress span { display: block; height: 100%; border-radius: 3px; background: var(--accent); }

  .empty {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 6px;
    padding: 48px 24px;
    text-align: center;
    color: var(--muted);
    background: var(--surface);
    border: 1px dashed var(--border-strong);
    border-radius: var(--radius-lg);
  }
  .empty .fox { width: 104px; height: 104px; margin-bottom: 8px; }
  .empty .paw { width: 44px; height: 44px; margin-bottom: 8px; opacity: 0.8; }
  .empty strong { color: var(--text); font-size: 17px; }

  @media (max-width: 760px) {
    .shell { grid-template-columns: 1fr; }
    .sidebar {
      position: sticky;
      height: auto;
      flex-direction: row;
      align-items: center;
      overflow-x: auto;
      padding: 10px 12px;
      border-right: 0;
      border-bottom: 1px solid var(--border);
      z-index: 1;
      backdrop-filter: blur(12px);
    }
    .brand { margin: 0 8px 0 4px; font-size: 17px; }
    .brand span { display: none; }
    .nav-link { padding: 8px 12px; white-space: nowrap; }
    .sidebar-fox { display: none; }
    .content { padding: 28px 16px 48px; }
  }
)CSS";

// Paw prints behind the page and a paw cursor on links, when paw details are on.
std::string PawDetailsStyle(const Settings& settings) {
  if (!settings.paw_details) {
    return "";
  }
  // The accent is "#RRGGBB"; '#' has to be escaped inside a data URL.
  const std::string accent = "%23" + settings.accent_color.substr(1);
  const std::string trail =
      "url(\"data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' "
      "width='180' height='180' viewBox='0 0 180 180'>"
      "<g fill='%23ffe9dc' fill-opacity='0.04'>" +
      PawShapesForCss("translate(18 22) scale(0.42) rotate(-24 32 32)") +
      PawShapesForCss("translate(58 64) scale(0.42) rotate(-10 32 32)") +
      PawShapesForCss("translate(108 108) scale(0.42) rotate(-26 32 32)") +
      PawShapesForCss("translate(140 150) scale(0.42) rotate(-12 32 32)") +
      "</g></svg>\")";
  const std::string cursor =
      "url(\"data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' "
      "width='28' height='28' viewBox='-4 -4 72 72'>"
      "<g fill='" + accent + "' stroke='%231B1418' stroke-width='4'>" +
      PawShapesForCss("") + "</g></svg>\") 14 14, pointer";
  return "  .backdrop::before { content: \"\"; position: absolute; inset: 0; "
         "background-image: " + trail + "; background-size: 180px 180px; }\n"
         "  a, button, select, summary, label.switch { cursor: " + cursor + "; }\n";
}

// Everything up to and including <body>, plus the background layer.
std::string PageStart(const Settings& settings,
                      const std::string& title,
                      const std::string& page_style,
                      const std::string& extra_head) {
  std::string html =
      "<!doctype html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n"
      "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n";
  html += extra_head;
  html += "<title>" + Escape(title) + "</title>\n<style>";
  html += kBaseStyle;
  html += page_style;
  html += PawDetailsStyle(settings);
  // The accent was checked as "#RRGGBB" when the settings were read, so it is
  // safe in the stylesheet.
  html += "  :root { --accent: " + settings.accent_color + "; }\n";
  html += "</style>\n</head>\n<body>\n<div class=\"backdrop\" style=\"background: " +
          Escape(settings.home_background) + "\"></div>\n";
  return html;
}

// The sidebar shell, opened. |active| is the host of the current page.
std::string ShellStart(const Settings& settings,
                       const std::string& title,
                       const std::string& active,
                       const std::string& subtitle,
                       const std::string& page_style,
                       const std::string& extra_head) {
  std::string html = PageStart(settings, title,
                               std::string(kShellStyle) + page_style, extra_head);
  html += "<div class=\"shell\">\n<aside class=\"sidebar\">\n"
          "  <a class=\"brand\" href=\"pawnet://home\">" + PawSvg("paw") +
          "<span>PawNet</span></a>\n";
  struct Link {
    const char* host;
    const char* label;
    const char* icon;
  };
  const Link links[] = {
      {"home", "Home", "home"},
      {"bookmarks", "Bookmarks", "star"},
      {"history", "History", "clock"},
      {"downloads", "Downloads", "download"},
      {"settings", "Settings", "sliders"},
  };
  for (const Link& link : links) {
    const bool is_active = active == link.host;
    html += std::string("  <a class=\"nav-link") + (is_active ? " active" : "") +
            "\" href=\"pawnet://" + link.host + "\"" +
            (is_active ? " aria-current=\"page\"" : "") + ">" + Icon(link.icon) +
            link.label + "</a>\n";
  }
  if (settings.mascot) {
    html += "  <div class=\"sidebar-fox\">" + FoxSvg("") + "</div>\n";
  }
  html += "</aside>\n<main class=\"content\">\n<header class=\"page-head\"><h1>" +
          Escape(title) + "</h1>";
  if (!subtitle.empty()) {
    html += "<p>" + Escape(subtitle) + "</p>";
  }
  html += "</header>\n";
  return html;
}

const char kShellEnd[] = "</main>\n</div>\n</body>\n</html>\n";

std::string NoticeHtml(const Notice& notice) {
  if (notice.text.empty()) {
    return "";
  }
  return std::string("<p class=\"notice") + (notice.is_error ? " error" : "") +
         "\" role=\"status\">" + Escape(notice.text) + "</p>\n";
}

// An empty list: the fox when the mascot is on, otherwise the paw.
std::string EmptyState(const Settings& settings,
                       const std::string& title,
                       const std::string& text) {
  return "<div class=\"empty\">" +
         (settings.mascot ? FoxSvg("") : PawSvg("paw")) + "<strong>" +
         Escape(title) + "</strong><span>" + Escape(text) + "</span></div>\n";
}

// ---------------------------------------------------------------------------
// Home page.

const char kHomeStyle[] = R"CSS(
  main.home {
    min-height: 100vh;
    padding: 10vh 16px 48px;
    display: flex;
    flex-direction: column;
    align-items: center;
  }
  main.home.top { padding-top: 5vh; }
  .hero { width: min(620px, 100%); display: flex; flex-direction: column; align-items: center; }
  .mascot { display: flex; align-items: flex-end; gap: 14px; margin-bottom: 8px; animation: rise 0.5s ease-out both; }
  .mascot .fox { width: 112px; height: 112px; filter: drop-shadow(0 10px 24px rgba(0, 0, 0, 0.35)); }
  .bubble {
    position: relative;
    margin-bottom: 44px;
    padding: 12px 16px;
    max-width: 320px;
    background: var(--surface-strong);
    border: 1px solid var(--border-strong);
    border-radius: 18px 18px 18px 6px;
  }
  .bubble strong { display: block; font-size: 15px; }
  .bubble span { color: var(--muted); font-size: 14px; }
  .bubble time { color: var(--muted); font-size: 13px; font-variant-numeric: tabular-nums; }
  .greeting-line { margin: 0 0 14px; color: var(--muted); animation: rise 0.5s ease-out both; }
  .greeting-line time { margin-left: 8px; font-variant-numeric: tabular-nums; }
  .wordmark {
    display: flex;
    align-items: center;
    gap: 12px;
    margin: 4px 0 26px;
    font-size: 46px;
    font-weight: 800;
    letter-spacing: -1px;
    animation: rise 0.5s 0.05s ease-out both;
  }
  .wordmark .paw { width: 46px; height: 46px; }
  .search { position: relative; width: 100%; animation: rise 0.5s 0.1s ease-out both; }
  .search .icon { position: absolute; left: 22px; top: 50%; transform: translateY(-50%); color: var(--faint); width: 22px; height: 22px; }
  .search input {
    width: 100%;
    padding: 18px 24px 18px 58px;
    font: inherit;
    font-size: 17px;
    color: var(--text);
    background: rgba(255, 244, 236, 0.06);
    border: 1px solid var(--border-strong);
    border-radius: 999px;
    outline: none;
    box-shadow: 0 12px 40px rgba(0, 0, 0, 0.28);
    transition: border-color 0.2s, box-shadow 0.2s, background-color 0.2s;
  }
  .search input::placeholder { color: var(--faint); }
  .search input:focus { border-color: var(--accent-line); box-shadow: 0 0 0 5px var(--accent-soft), 0 12px 40px rgba(0, 0, 0, 0.28); }
  .tiles {
    width: min(620px, 100%);
    margin-top: 34px;
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(124px, 1fr));
    gap: 12px;
    animation: rise 0.5s 0.15s ease-out both;
  }
  .tile {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
    padding: 18px 10px 14px;
    text-decoration: none;
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: var(--radius-lg);
    transition: transform 0.18s, background-color 0.18s, border-color 0.18s;
  }
  .tile:hover, .tile:focus-visible { transform: translateY(-3px); background: var(--surface-strong); border-color: var(--accent-line); }
  .tile .badge { width: 48px; height: 48px; border-radius: 16px; font-size: 19px; }
  .tile-name { max-width: 100%; font-size: 14px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
  .quick {
    margin-top: 34px;
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    gap: 8px;
    animation: rise 0.5s 0.2s ease-out both;
  }
  .quick a {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    padding: 8px 14px;
    font-size: 14px;
    color: var(--muted);
    text-decoration: none;
    border: 1px solid var(--border);
    border-radius: 999px;
    transition: color 0.15s, background-color 0.15s, border-color 0.15s;
  }
  .quick a .icon { width: 17px; height: 17px; }
  .quick a:hover { color: var(--text); background: var(--surface); border-color: var(--border-strong); }
  @media (max-width: 520px) {
    .wordmark { font-size: 36px; }
    .wordmark .paw { width: 36px; height: 36px; }
    .mascot .fox { width: 88px; height: 88px; }
  }
)CSS";

}  // namespace

std::string HomePageHtml(const Settings& settings) {
  std::string html = PageStart(settings, "Home", kHomeStyle, "");
  html += std::string("<main class=\"home") +
          (settings.home_layout == HomeLayout::kTop ? " top" : "") + "\">\n";
  html += "<section class=\"hero\">\n";

  // The greeting is filled in by the script, in the viewer's own time.
  if (settings.mascot) {
    html += "  <div class=\"mascot\">" + FoxSvg("") +
            "<div class=\"bubble\"><strong id=\"greeting\">Hello!</strong>"
            "<span>Where shall we sniff around today?</span>";
    if (settings.home_greeting) {
      html += "<br><time id=\"clock\"></time>";
    }
    html += "</div></div>\n";
  } else if (settings.home_greeting) {
    html += "  <p class=\"greeting-line\"><span id=\"greeting\"></span>"
            "<time id=\"clock\"></time></p>\n";
  }

  html += "  <h1 class=\"wordmark\">" + PawSvg("paw") + "PawNet</h1>\n";
  html += "  <form id=\"search\" class=\"search\" data-search=\"" +
          Escape(settings.search_url) + "\">" + Icon("search") +
          "<input name=\"q\" type=\"search\" placeholder=\"Search the web\" "
          "autocomplete=\"off\" autofocus aria-label=\"Search the web\"></form>\n";
  html += "</section>\n";

  if (!settings.shortcuts.empty()) {
    html += "<nav class=\"tiles\" aria-label=\"Shortcuts\">\n";
    for (const Shortcut& shortcut : settings.shortcuts) {
      html += "  <a class=\"tile\" href=\"" + Escape(shortcut.url) +
              "\"><span class=\"badge\">" + Escape(Initial(shortcut.name)) +
              "</span><span class=\"tile-name\">" + Escape(shortcut.name) +
              "</span></a>\n";
    }
    html += "</nav>\n";
  }

  html += "<nav class=\"quick\" aria-label=\"PawNet pages\">"
          "<a href=\"pawnet://bookmarks\">" + Icon("star") + "Bookmarks</a>"
          "<a href=\"pawnet://history\">" + Icon("clock") + "History</a>"
          "<a href=\"pawnet://downloads\">" + Icon("download") + "Downloads</a>"
          "<a href=\"pawnet://settings\">" + Icon("sliders") + "Settings</a>"
          "</nav>\n</main>\n";

  html += R"HTML(<script>
  const form = document.getElementById('search');
  form.addEventListener('submit', (event) => {
    event.preventDefault();
    const query = form.q.value.trim();
    if (query) {
      window.location.href = form.dataset.search + encodeURIComponent(query);
    }
  });

  const greeting = document.getElementById('greeting');
  const clock = document.getElementById('clock');
  const update = () => {
    const now = new Date();
    const hour = now.getHours();
    if (greeting) {
      const text = hour < 5 ? 'Good night' : hour < 12 ? 'Good morning'
        : hour < 18 ? 'Good afternoon' : 'Good evening';
      greeting.textContent = greeting.tagName === 'STRONG' ? text + '!' : text;
    }
    if (clock) {
      clock.textContent = now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    }
  };
  update();
  setInterval(update, 15000);
</script>
</body>
</html>
)HTML";
  return html;
}

// ---------------------------------------------------------------------------
// Settings page.

namespace {

const char kSettingsStyle[] = R"CSS(
  .card {
    margin-bottom: 18px;
    padding: 22px 22px 8px;
    background: var(--surface);
    border: 1px solid var(--border);
    border-radius: var(--radius-lg);
  }
  .card h2 { display: flex; align-items: center; gap: 10px; margin: 0 0 4px; font-size: 18px; }
  .card h2 .icon { color: var(--accent); }
  .card > p { margin: 0 0 14px; color: var(--muted); font-size: 14px; }
  .setting {
    display: grid;
    grid-template-columns: minmax(0, 1fr) minmax(0, 1.25fr);
    gap: 8px 20px;
    align-items: center;
    padding: 14px 0;
    border-top: 1px solid var(--border);
  }
  .setting-label { font-weight: 600; }
  .setting-label small { display: block; font-weight: 400; color: var(--muted); font-size: 13px; }
  .setting.wide { grid-template-columns: 1fr; }
  textarea.input { min-height: 132px; resize: vertical; font-family: ui-monospace, "SF Mono", Menlo, monospace; font-size: 13px; line-height: 1.6; }

  /* Choice buttons for a small set of options. */
  .segmented { display: inline-flex; padding: 4px; gap: 4px; background: rgba(0, 0, 0, 0.22); border: 1px solid var(--border); border-radius: 999px; }
  .segmented input { position: absolute; opacity: 0; pointer-events: none; }
  .segmented label { padding: 7px 14px; font-size: 14px; color: var(--muted); border-radius: 999px; cursor: pointer; }
  .segmented input:checked + label { color: var(--on-accent); background: var(--accent); font-weight: 700; }
  .segmented input:focus-visible + label { outline: 2px solid var(--accent); outline-offset: 2px; }

  /* On/off switches. A hidden "off" field comes first, so an unticked box still sends a value. */
  label.switch { display: inline-flex; align-items: center; gap: 12px; cursor: pointer; justify-self: start; }
  .switch input { position: absolute; opacity: 0; pointer-events: none; }
  .switch .track {
    position: relative;
    width: 46px;
    height: 26px;
    border-radius: 999px;
    background: rgba(255, 244, 236, 0.14);
    transition: background-color 0.2s;
  }
  .switch .track::after {
    content: "";
    position: absolute;
    top: 3px;
    left: 3px;
    width: 20px;
    height: 20px;
    border-radius: 50%;
    background: #FFF6EF;
    box-shadow: 0 2px 6px rgba(0, 0, 0, 0.3);
    transition: transform 0.2s;
  }
  .switch input:checked + .track { background: var(--accent); }
  .switch input:checked + .track::after { transform: translateX(20px); }
  .switch input:focus-visible + .track { outline: 2px solid var(--accent); outline-offset: 2px; }
  .switch .state { color: var(--muted); font-size: 14px; }

  .presets { display: flex; gap: 8px; }
  .colors { display: grid; grid-template-columns: repeat(auto-fill, minmax(150px, 1fr)); gap: 10px; }
  .color {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px 10px;
    background: rgba(0, 0, 0, 0.2);
    border: 1px solid var(--border);
    border-radius: var(--radius-sm);
    font-size: 14px;
  }
  .color input[type=color] { width: 34px; height: 34px; padding: 0; border: 0; border-radius: 10px; background: none; cursor: pointer; }
  .color input[type=color]::-webkit-color-swatch-wrapper { padding: 0; }
  .color input[type=color]::-webkit-color-swatch { border: 2px solid var(--border-strong); border-radius: 10px; }
  .color small { display: block; color: var(--faint); font-family: ui-monospace, Menlo, monospace; font-size: 12px; }

  .save-bar {
    position: sticky;
    bottom: 16px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    margin-top: 8px;
    padding: 12px 12px 12px 20px;
    background: rgba(28, 24, 30, 0.85);
    border: 1px solid var(--border-strong);
    border-radius: 999px;
    backdrop-filter: blur(14px);
    box-shadow: 0 14px 40px rgba(0, 0, 0, 0.35);
  }
  .save-bar span { color: var(--muted); font-size: 14px; }
  @media (max-width: 760px) {
    .setting { grid-template-columns: 1fr; }
    .save-bar { border-radius: var(--radius-lg); }
  }
)CSS";

std::string SettingRow(const std::string& label,
                       const std::string& hint,
                       const std::string& control) {
  std::string html = "<div class=\"setting\"><div class=\"setting-label\">" +
                     Escape(label);
  if (!hint.empty()) {
    html += "<small>" + Escape(hint) + "</small>";
  }
  return html + "</div><div>" + control + "</div></div>\n";
}

std::string TextInput(const std::string& name,
                      const std::string& value,
                      const std::string& label) {
  return "<input class=\"input\" type=\"text\" name=\"" + name + "\" value=\"" +
         Escape(value) + "\" aria-label=\"" + Escape(label) +
         "\" spellcheck=\"false\">";
}

std::string Switch(const std::string& name, bool on, const std::string& label) {
  return "<input type=\"hidden\" name=\"" + name +
         "\" value=\"off\"><label class=\"switch\"><input type=\"checkbox\" "
         "name=\"" + name + "\" value=\"on\"" + (on ? " checked" : "") +
         " aria-label=\"" + Escape(label) +
         "\"><span class=\"track\"></span><span class=\"state\">" +
         (on ? "On" : "Off") + "</span></label>";
}

std::string Segmented(const std::string& name,
                      const std::vector<std::pair<std::string, std::string>>& options,
                      const std::string& selected) {
  std::string html = "<div class=\"segmented\" role=\"radiogroup\">";
  for (const auto& [value, text] : options) {
    const std::string id = name + "-" + value;
    html += "<input type=\"radio\" id=\"" + id + "\" name=\"" + name +
            "\" value=\"" + value + "\"" + (value == selected ? " checked" : "") +
            "><label for=\"" + id + "\">" + Escape(text) + "</label>";
  }
  return html + "</div>";
}

std::string ColorInput(const std::string& name,
                       const std::string& label,
                       const std::string& value) {
  return "<label class=\"color\"><input type=\"color\" name=\"" + name +
         "\" value=\"" + Escape(value) + "\"><span>" + Escape(label) +
         "<small>" + Escape(value) + "</small></span></label>";
}

}  // namespace

std::string SettingsPageHtml(const Settings& settings, const Notice& notice) {
  std::string html =
      ShellStart(settings, "Settings", "settings",
                 "Make PawNet yours. Changes are saved to your configuration "
                 "file and applied right away.",
                 kSettingsStyle, "");
  html += NoticeHtml(notice);
  html += "<form method=\"post\" action=\"pawnet://settings/save\">\n";

  html += "<section class=\"card\"><h2>" + Icon("home") +
          "Home page</h2><p>What you see when you open PawNet or a new tab.</p>\n";
  html += SettingRow("Start page", "pawnet://home is the PawNet home page",
                     TextInput("home_page", settings.home_page, "Start page"));
  html += SettingRow("Search address", "Your search is added at the end",
                     TextInput("search_url", settings.search_url, "Search address"));
  html += SettingRow("Layout", "",
                     Segmented("home_layout",
                               {{"centered", "Centred"}, {"top", "At the top"}},
                               settings.home_layout == HomeLayout::kTop ? "top"
                                                                        : "centered"));
  html += SettingRow("Reopen my tabs", "Start where you left off, instead of the home page",
                     Switch("restore_session", settings.restore_session,
                            "Reopen my tabs"));
  html += SettingRow("Greeting and clock", "",
                     Switch("home_greeting", settings.home_greeting,
                            "Greeting and clock"));
  html += "</section>\n";

  html += "<section class=\"card\"><h2>" + Icon("star") +
          "Shortcuts</h2><p>One per line, as <code>Name | address</code>.</p>\n";
  std::string shortcuts;
  for (const Shortcut& shortcut : settings.shortcuts) {
    shortcuts += shortcut.name + " | " + shortcut.url + "\n";
  }
  html += "<div class=\"setting wide\"><textarea class=\"input\" name=\"shortcuts\" "
          "aria-label=\"Shortcuts\" spellcheck=\"false\">" +
          Escape(shortcuts) + "</textarea></div>\n</section>\n";

  html += "<section class=\"card\"><h2>" + Icon("sliders") +
          "Look and feel</h2><p>Colours of the pages and of the browser itself.</p>\n";
  html += SettingRow("Background", "Any CSS colour or gradient",
                     TextInput("home_background", settings.home_background,
                               "Background"));
  html += SettingRow(
      "Browser theme", "Fills in the toolbar and tab colours below",
      "<div class=\"presets\"><button class=\"button\" type=\"button\" "
      "data-preset=\"dark\">Dark</button><button class=\"button\" "
      "type=\"button\" data-preset=\"light\">Light</button></div>");
  html += "<div class=\"setting wide\"><div class=\"colors\">" +
          ColorInput("accent_color", "Accent", settings.accent_color) +
          ColorInput("toolbar_color", "Toolbar", ColorToHex(settings.toolbar_color)) +
          ColorInput("active_tab_color", "Active tab",
                     ColorToHex(settings.active_tab_color)) +
          ColorInput("inactive_tab_color", "Other tabs",
                     ColorToHex(settings.inactive_tab_color)) +
          "</div></div>\n</section>\n";

  html += "<section class=\"card\"><h2>" + PawSvg("icon paw") +
          "Furry touches</h2><p>A little fluff, or none at all.</p>\n";
  html += SettingRow("Fox mascot", "On the home page and in empty lists",
                     Switch("mascot", settings.mascot, "Fox mascot"));
  html += SettingRow("Paw details", "Paw prints in the background and a paw cursor",
                     Switch("paw_details", settings.paw_details, "Paw details"));
  html += "</section>\n";

  html += "<section class=\"card\"><h2>" + Icon("clock") +
          "Privacy</h2><p>What PawNet remembers about your browsing.</p>\n";
  html += SettingRow("History", "Record the web pages you visit",
                     Switch("history", settings.history, "History"));
  html += "</section>\n";

  html += "<div class=\"save-bar\"><span>Saved to your configuration file</span>"
          "<button class=\"button primary\" type=\"submit\">Save changes</button>"
          "</div>\n</form>\n";

  // Keep the switch labels and colour codes in step with the controls.
  html += R"HTML(<script>
  for (const box of document.querySelectorAll('.switch input')) {
    box.addEventListener('change', () => {
      box.parentElement.querySelector('.state').textContent = box.checked ? 'On' : 'Off';
    });
  }
  const presets = {
    dark: { toolbar_color: '#1F1B22', active_tab_color: '#F4EEE8', inactive_tab_color: '#A89F99' },
    light: { toolbar_color: '#F5F5F5', active_tab_color: '#1A1A1A', inactive_tab_color: '#8A8A8A' },
  };
  for (const button of document.querySelectorAll('[data-preset]')) {
    button.addEventListener('click', () => {
      for (const [name, value] of Object.entries(presets[button.dataset.preset])) {
        const picker = document.querySelector(`input[name="${name}"]`);
        picker.value = value.toLowerCase();
        picker.parentElement.querySelector('small').textContent = value;
      }
    });
  }
  for (const picker of document.querySelectorAll('.color input')) {
    picker.addEventListener('input', () => {
      picker.parentElement.querySelector('small').textContent = picker.value.toUpperCase();
    });
  }
</script>
)HTML";
  return html + kShellEnd;
}

// ---------------------------------------------------------------------------
// Bookmarks, history and downloads.

std::string BookmarksPageHtml(const Settings& settings,
                              const std::vector<Bookmark>& bookmarks,
                              const Notice& notice) {
  std::string html = ShellStart(settings, "Bookmarks", "bookmarks",
                                "Pages you starred, in the order you saved them.",
                                "", "");
  html += NoticeHtml(notice);
  if (bookmarks.empty()) {
    html += EmptyState(settings, "No bookmarks yet",
                       "Press the star in the toolbar to keep the page you are on.");
    return html + kShellEnd;
  }

  html += "<ul class=\"list\">\n";
  for (const Bookmark& bookmark : bookmarks) {
    html += "  <li class=\"item\"><span class=\"badge\">" +
            Escape(Initial(bookmark.title)) +
            "</span><div class=\"item-text\"><a class=\"item-title\" href=\"" +
            Escape(bookmark.url) + "\">" + Escape(bookmark.title) +
            "</a><span class=\"item-sub\">" + Escape(bookmark.url) +
            "</span></div><form method=\"post\" action=\"pawnet://bookmarks/remove\">"
            "<input type=\"hidden\" name=\"url\" value=\"" + Escape(bookmark.url) +
            "\"><button class=\"icon-button\" type=\"submit\" title=\"Remove\" "
            "aria-label=\"Remove " + Escape(bookmark.title) + "\">" +
            Icon("trash") + "</button></form></li>\n";
  }
  html += "</ul>\n";
  return html + kShellEnd;
}

std::string HistoryPageHtml(const Settings& settings,
                            const std::vector<HistoryEntry>& entries,
                            const Notice& notice) {
  std::string html = ShellStart(settings, "History", "history",
                                "The trail of pages you visited.", "", "");
  html += NoticeHtml(notice);
  if (!settings.history) {
    html += NoticeHtml({"History is off, so new visits are not recorded. "
                        "You can turn it on in Settings.",
                        false});
  }

  if (entries.empty()) {
    html += EmptyState(settings, "No trail yet",
                       "Go sniff around the web, the pages you visit will "
                       "show up here.");
    return html + kShellEnd;
  }

  html += "<div class=\"row-tools\"><label class=\"search-field\">" +
          Icon("search") +
          "<input class=\"input\" id=\"filter\" type=\"search\" "
          "placeholder=\"Search history\" aria-label=\"Search history\"></label>"
          "<form method=\"post\" action=\"pawnet://history/clear\">"
          "<button class=\"button danger\" type=\"submit\">" + Icon("trash") +
          "Clear all</button></form></div>\n";

  // Newest first. The script groups the rows by day and writes the times in
  // the viewer's own format.
  html += "<ul class=\"list\" id=\"entries\">\n";
  for (auto entry = entries.rbegin(); entry != entries.rend(); ++entry) {
    const std::string& title = entry->title.empty() ? entry->url : entry->title;
    html += "  <li class=\"item\" data-time=\"" + std::to_string(entry->time) +
            "\"><span class=\"badge\">" + Escape(Initial(title)) +
            "</span><div class=\"item-text\"><a class=\"item-title\" href=\"" +
            Escape(entry->url) + "\">" + Escape(title) +
            "</a><span class=\"item-sub\">" + Escape(entry->url) +
            "</span></div><time class=\"item-meta\"></time></li>\n";
  }
  html += "</ul>\n";
  html += R"HTML(<script>
  const list = document.getElementById('entries');
  const rows = [...list.querySelectorAll('li')];
  const dayName = (date) => {
    const today = new Date(); today.setHours(0, 0, 0, 0);
    const day = new Date(date); day.setHours(0, 0, 0, 0);
    const diff = Math.round((today - day) / 86400000);
    if (diff === 0) return 'Today';
    if (diff === 1) return 'Yesterday';
    return date.toLocaleDateString([], { weekday: 'long', day: 'numeric', month: 'long' });
  };
  let lastDay = '';
  for (const row of rows) {
    const date = new Date(Number(row.dataset.time) * 1000);
    row.querySelector('time').textContent =
      date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
    const name = dayName(date);
    if (name !== lastDay) {
      const heading = document.createElement('li');
      heading.className = 'group-title';
      heading.textContent = name;
      list.insertBefore(heading, row);
      lastDay = name;
    }
  }
  const filter = document.getElementById('filter');
  filter.addEventListener('input', () => {
    const query = filter.value.trim().toLowerCase();
    for (const row of rows) {
      row.hidden = query !== '' && !row.textContent.toLowerCase().includes(query);
    }
    for (const heading of list.querySelectorAll('.group-title')) {
      let next = heading.nextElementSibling, visible = false;
      while (next && !next.classList.contains('group-title')) {
        visible = visible || !next.hidden;
        next = next.nextElementSibling;
      }
      heading.hidden = !visible;
    }
  });
</script>
)HTML";
  return html + kShellEnd;
}

std::string DownloadsPageHtml(const Settings& settings,
                              const std::vector<DownloadRecord>& downloads) {
  bool in_progress = false;
  for (const DownloadRecord& download : downloads) {
    in_progress = in_progress || download.status == "downloading";
  }
  // While something downloads, the page refreshes itself to show progress.
  std::string html = ShellStart(
      settings, "Downloads", "downloads",
      "Files fetched during this session, saved in your Downloads folder.", "",
      in_progress ? "<meta http-equiv=\"refresh\" content=\"1\">\n" : "");

  const std::string folder = DownloadsDirectory();
  if (!folder.empty()) {
    html += "<div class=\"row-tools\"><a class=\"button\" href=\"file://" +
            Escape(folder) + "/\">" + Icon("folder") +
            "Open the Downloads folder</a></div>\n";
  }

  if (downloads.empty()) {
    html += EmptyState(settings, "Nothing fetched yet",
                       "Files you download will appear here.");
    return html + kShellEnd;
  }

  html += "<ul class=\"list\">\n";
  for (const DownloadRecord& download : downloads) {
    const bool saved = download.status == "saved";
    std::string status = download.status;
    if (download.status == "downloading" && download.percent >= 0) {
      status = std::to_string(download.percent) + "%";
    }
    html += "  <li class=\"item\"><span class=\"badge\">" + Icon("file") +
            "</span><div class=\"item-text\">";
    if (saved) {
      html += "<a class=\"item-title\" href=\"file://" + Escape(download.path) +
              "\">" + Escape(download.name) + "</a>";
    } else {
      html += "<span class=\"item-title\">" + Escape(download.name) + "</span>";
    }
    html += "<span class=\"item-sub\">" + Escape(download.path) + "</span>";
    if (download.status == "downloading" && download.percent >= 0) {
      html += "<div class=\"progress\"><span style=\"width: " +
              std::to_string(download.percent) + "%\"></span></div>";
    }
    html += "</div><span class=\"status " + Escape(download.status) + "\">" +
            Escape(status) + "</span></li>\n";
  }
  html += "</ul>\n";
  return html + kShellEnd;
}
