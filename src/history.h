#ifndef PAWNET_SRC_HISTORY_H_
#define PAWNET_SRC_HISTORY_H_

#include <cstdint>
#include <string>
#include <vector>

struct HistoryEntry {
  std::string title;
  std::string url;
  // Seconds since the Unix epoch.
  int64_t time = 0;
};

// History is kept in history.json, next to the configuration file. As with
// bookmarks, every function works under one lock, so the window and the history
// page can use them from different threads. Only the newest kMaxHistoryEntries
// visits are kept.
constexpr size_t kMaxHistoryEntries = 2000;

std::string HistoryPath();

// All visits, oldest first. Problems reading the file are reported on stderr
// and give an empty list.
std::vector<HistoryEntry> LoadHistory();

// Records a visit to |url| now. Returns false and sets |error| on failure.
bool AddHistoryEntry(const std::string& title,
                     const std::string& url,
                     std::string* error);

// Gives the newest visit its page title, when that visit is for |url|. Titles
// often arrive after the page has loaded.
bool UpdateLatestHistoryTitle(const std::string& url,
                              const std::string& title,
                              std::string* error);

bool ClearHistory(std::string* error);

#endif  // PAWNET_SRC_HISTORY_H_
