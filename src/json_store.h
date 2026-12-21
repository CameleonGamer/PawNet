#ifndef PAWNET_SRC_JSON_STORE_H_
#define PAWNET_SRC_JSON_STORE_H_

#include <map>
#include <string>
#include <vector>

// Small JSON files holding a list of flat objects with string values, such as
// bookmarks.json and history.json. Only this shape is read and written.

using JsonObject = std::map<std::string, std::string>;

// Reads |path|. A missing file gives an empty list and returns true. Returns
// false and sets |error| when the file is not a list of flat objects.
bool ReadJsonObjects(const std::string& path,
                     std::vector<JsonObject>* objects,
                     std::string* error);

// Writes |objects| to |path| through a temporary file, so a failed write keeps
// the old file. Keys are written in |key_order|; other keys are not written.
bool WriteJsonObjects(const std::string& path,
                      const std::vector<JsonObject>& objects,
                      const std::vector<std::string>& key_order,
                      std::string* error);

#endif  // PAWNET_SRC_JSON_STORE_H_
