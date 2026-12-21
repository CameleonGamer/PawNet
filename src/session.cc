#include "src/session.h"

#include <filesystem>
#include <iostream>

#include "src/json_store.h"
#include "src/settings.h"

namespace {

std::string SessionPath() {
  const std::string settings_path = SettingsPath();
  if (settings_path.empty()) {
    return "";
  }
  return (std::filesystem::path(settings_path).parent_path() / "session.json")
      .string();
}

}  // namespace

std::vector<std::string> LoadSession() {
  std::vector<JsonObject> objects;
  std::string error;
  if (!ReadJsonObjects(SessionPath(), &objects, &error)) {
    std::cerr << error << "\n";
  }
  std::vector<std::string> urls;
  for (const JsonObject& object : objects) {
    const auto url = object.find("url");
    if (url != object.end() && !url->second.empty()) {
      urls.push_back(url->second);
    }
  }
  return urls;
}

bool SaveSession(const std::vector<std::string>& urls, std::string* error) {
  std::vector<JsonObject> objects;
  for (const std::string& url : urls) {
    objects.push_back({{"url", url}});
  }
  return WriteJsonObjects(SessionPath(), objects, {"url"}, error);
}
