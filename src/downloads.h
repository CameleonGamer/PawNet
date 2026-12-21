#ifndef PAWNET_SRC_DOWNLOADS_H_
#define PAWNET_SRC_DOWNLOADS_H_

#include <cstdint>
#include <string>
#include <vector>

// Folder that downloads are saved to: $HOME/Downloads. It is created on first
// use, and "" is returned when no home directory is known.
std::string DownloadsDirectory();

// A path inside |directory| for a file called |suggested_name|. The name is
// reduced to its last component, and " (1)", " (2)"... is added before the
// extension when the file already exists, so nothing is overwritten.
std::string UniqueDownloadPath(const std::string& directory,
                               const std::string& suggested_name);

// A download of this session, as shown on pawnet://downloads.
struct DownloadRecord {
  uint32_t id = 0;
  std::string name;
  std::string path;
  // "downloading", "saved", "failed" or "cancelled".
  std::string status;
  // 0-100, or -1 when the size is unknown.
  int percent = -1;
  int64_t received_bytes = 0;
};

// Adds |record|, or replaces the record with the same id. Safe to call from
// any thread, like RecentDownloads().
void RecordDownload(const DownloadRecord& record);

// Downloads of this session, newest first. They are not kept after the
// browser closes.
std::vector<DownloadRecord> RecentDownloads();

#endif  // PAWNET_SRC_DOWNLOADS_H_
