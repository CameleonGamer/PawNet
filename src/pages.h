#ifndef PAWNET_SRC_PAGES_H_
#define PAWNET_SRC_PAGES_H_

#include <string>
#include <vector>

#include "src/bookmarks.h"
#include "src/downloads.h"
#include "src/history.h"
#include "src/settings.h"

// HTML for the internal pages. Each page is self-contained (styles, icons and
// the fox are inline) and follows the settings: accent colour, background,
// paw details and mascot. The settings, bookmarks, history and downloads pages
// share a sidebar; the home page stands on its own.

// A message shown at the top of a page. An empty text shows nothing.
struct Notice {
  std::string text;
  bool is_error = false;
};

std::string HomePageHtml(const Settings& settings);
std::string SettingsPageHtml(const Settings& settings, const Notice& notice);
std::string BookmarksPageHtml(const Settings& settings,
                              const std::vector<Bookmark>& bookmarks,
                              const Notice& notice);
std::string HistoryPageHtml(const Settings& settings,
                            const std::vector<HistoryEntry>& entries,
                            const Notice& notice);
std::string DownloadsPageHtml(const Settings& settings,
                              const std::vector<DownloadRecord>& downloads);

#endif  // PAWNET_SRC_PAGES_H_
