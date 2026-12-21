#include "src/history.h"

#include <chrono>
#include <cstdlib>
#include <filesystem>
#include <iostream>
#include <mutex>

#include "src/json_store.h"
#include "src/settings.h"

namespace {

std::mutex& FileMutex() {
  static std::mutex mutex;
  return mutex;
}

bool ReadHistory(std::vector<HistoryEntry>* entries, std::string* error) {
  entries->clear();
  std::vector<JsonObject> objects;
  if (!ReadJsonObjects(HistoryPath(), &objects, error)) {
    return false;
  }
  for (const JsonObject& object : objects) {
    const auto url = object.find("url");
    if (url == object.end() || url->second.empty()) {
      continue;
    }
    HistoryEntry entry;
    entry.url = url->second;
    const auto title = object.find("title");
    entry.title = title == object.end() ? "" : title->second;
    const auto time = object.find("time");
    if (time != object.end()) {
      entry.time = std::strtoll(time->second.c_str(), nullptr, 10);
    }
    entries->push_back(entry);
  }
  return true;
}

bool WriteHistory(const std::vector<HistoryEntry>& entries,
                  std::string* error) {
  std::vector<JsonObject> objects;
  for (const HistoryEntry& entry : entries) {
    objects.push_back({{"title", entry.title},
                       {"url", entry.url},
                       {"time", std::to_string(entry.time)}});
  }
  return WriteJsonObjects(HistoryPath(), objects, {"time", "title", "url"},
                          error);
}

}  // namespace

std::string HistoryPath() {
  const std::string settings_path = SettingsPath();
  if (settings_path.empty()) {
    return "";
  }
  return (std::filesystem::path(settings_path).parent_path() / "history.json")
      .string();
}

std::vector<HistoryEntry> LoadHistory() {
  std::lock_guard<std::mutex> lock(FileMutex());
  std::vector<HistoryEntry> entries;
  std::string error;
  if (!ReadHistory(&entries, &error)) {
    std::cerr << error << "\n";
  }
  return entries;
}

bool AddHistoryEntry(const std::string& title,
                     const std::string& url,
                     std::string* error) {
  std::lock_guard<std::mutex> lock(FileMutex());
  std::vector<HistoryEntry> entries;
  if (!ReadHistory(&entries, error)) {
    return false;
  }
  const int64_t now = std::chrono::duration_cast<std::chrono::seconds>(
                          std::chrono::system_clock::now().time_since_epoch())
                          .count();
  // A page can report several loads in a row (redirects, a reload right
  // away); count them as one visit.
  if (!entries.empty() && entries.back().url == url &&
      now - entries.back().time < 10) {
    return true;
  }
  entries.push_back({title, url, now});
  if (entries.size() > kMaxHistoryEntries) {
    entries.erase(entries.begin(),
                  entries.begin() + (entries.size() - kMaxHistoryEntries));
  }
  return WriteHistory(entries, error);
}

bool UpdateLatestHistoryTitle(const std::string& url,
                              const std::string& title,
                              std::string* error) {
  std::lock_guard<std::mutex> lock(FileMutex());
  std::vector<HistoryEntry> entries;
  if (!ReadHistory(&entries, error)) {
    return false;
  }
  if (entries.empty() || entries.back().url != url ||
      entries.back().title == title) {
    return true;
  }
  entries.back().title = title;
  return WriteHistory(entries, error);
}

bool ClearHistory(std::string* error) {
  std::lock_guard<std::mutex> lock(FileMutex());
  return WriteHistory({}, error);
}
