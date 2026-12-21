#include "src/bookmarks.h"

#include <algorithm>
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

// Reads the file. A missing file is an empty list, not an error.
bool ReadBookmarks(std::vector<Bookmark>* bookmarks, std::string* error) {
  bookmarks->clear();
  std::vector<JsonObject> objects;
  if (!ReadJsonObjects(BookmarksPath(), &objects, error)) {
    return false;
  }
  for (const JsonObject& object : objects) {
    const auto url = object.find("url");
    if (url == object.end() || url->second.empty()) {
      continue;
    }
    const auto title = object.find("title");
    bookmarks->push_back(
        {title == object.end() ? url->second : title->second, url->second});
  }
  return true;
}

bool WriteBookmarks(const std::vector<Bookmark>& bookmarks, std::string* error) {
  std::vector<JsonObject> objects;
  for (const Bookmark& bookmark : bookmarks) {
    objects.push_back({{"title", bookmark.title}, {"url", bookmark.url}});
  }
  return WriteJsonObjects(BookmarksPath(), objects, {"title", "url"}, error);
}

}  // namespace

std::string BookmarksPath() {
  const std::string settings_path = SettingsPath();
  if (settings_path.empty()) {
    return "";
  }
  return (std::filesystem::path(settings_path).parent_path() / "bookmarks.json")
      .string();
}

std::vector<Bookmark> LoadBookmarks() {
  std::lock_guard<std::mutex> lock(FileMutex());
  std::vector<Bookmark> bookmarks;
  std::string error;
  if (!ReadBookmarks(&bookmarks, &error)) {
    std::cerr << error << "\n";
  }
  return bookmarks;
}

bool IsBookmarked(const std::string& url) {
  for (const Bookmark& bookmark : LoadBookmarks()) {
    if (bookmark.url == url) {
      return true;
    }
  }
  return false;
}

bool ToggleBookmark(const std::string& title,
                    const std::string& url,
                    bool* bookmarked,
                    std::string* error) {
  std::lock_guard<std::mutex> lock(FileMutex());
  std::vector<Bookmark> bookmarks;
  if (!ReadBookmarks(&bookmarks, error)) {
    return false;
  }

  const auto existing =
      std::find_if(bookmarks.begin(), bookmarks.end(),
                   [&url](const Bookmark& b) { return b.url == url; });
  if (existing != bookmarks.end()) {
    bookmarks.erase(existing);
    *bookmarked = false;
  } else {
    bookmarks.push_back({title.empty() ? url : title, url});
    *bookmarked = true;
  }
  return WriteBookmarks(bookmarks, error);
}

bool RemoveBookmark(const std::string& url, std::string* error) {
  std::lock_guard<std::mutex> lock(FileMutex());
  std::vector<Bookmark> bookmarks;
  if (!ReadBookmarks(&bookmarks, error)) {
    return false;
  }
  bookmarks.erase(std::remove_if(bookmarks.begin(), bookmarks.end(),
                                 [&url](const Bookmark& b) {
                                   return b.url == url;
                                 }),
                  bookmarks.end());
  return WriteBookmarks(bookmarks, error);
}
