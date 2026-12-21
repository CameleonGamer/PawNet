#include "src/downloads.h"

#include <cstdlib>
#include <algorithm>
#include <filesystem>
#include <mutex>

namespace fs = std::filesystem;

std::string DownloadsDirectory() {
  const char* home = std::getenv("HOME");
  if (!home || !*home) {
    return "";
  }
  const fs::path directory = fs::path(home) / "Downloads";
  std::error_code ec;
  fs::create_directories(directory, ec);
  return ec ? "" : directory.string();
}

std::string UniqueDownloadPath(const std::string& directory,
                               const std::string& suggested_name) {
  // Only the file name is kept, so a name cannot point outside the folder.
  std::string name = suggested_name;
  const size_t slash = name.find_last_of('/');
  if (slash != std::string::npos) {
    name = name.substr(slash + 1);
  }
  if (name.empty() || name == "." || name == "..") {
    name = "download";
  }

  const fs::path base(name);
  const std::string stem = base.stem().string();
  const std::string extension = base.extension().string();

  fs::path candidate = fs::path(directory) / name;
  for (int copy = 1; fs::exists(candidate); ++copy) {
    candidate = fs::path(directory) /
                (stem + " (" + std::to_string(copy) + ")" + extension);
  }
  return candidate.string();
}

namespace {

std::mutex& RecordsMutex() {
  static std::mutex mutex;
  return mutex;
}

// Oldest first; RecentDownloads() reverses it.
std::vector<DownloadRecord>& Records() {
  static std::vector<DownloadRecord> records;
  return records;
}

}  // namespace

void RecordDownload(const DownloadRecord& record) {
  std::lock_guard<std::mutex> lock(RecordsMutex());
  std::vector<DownloadRecord>& records = Records();
  const auto existing =
      std::find_if(records.begin(), records.end(),
                   [&record](const DownloadRecord& r) { return r.id == record.id; });
  if (existing != records.end()) {
    *existing = record;
  } else {
    records.push_back(record);
  }
}

std::vector<DownloadRecord> RecentDownloads() {
  std::lock_guard<std::mutex> lock(RecordsMutex());
  return std::vector<DownloadRecord>(Records().rbegin(), Records().rend());
}
