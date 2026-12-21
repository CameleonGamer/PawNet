#include "src/home_page.h"

#include <algorithm>
#include <cctype>
#include <cstdio>
#include <cstring>
#include <map>
#include <string>
#include <utility>
#include <vector>

#include "include/cef_parser.h"
#include "include/cef_task.h"
#include "include/wrapper/cef_stream_resource_handler.h"
#include "src/bookmarks.h"
#include "src/downloads.h"
#include "src/history.h"
#include "src/pages.h"

namespace {

// Serves a string as a readable stream. CefStreamReader::CreateForData does not
// copy its data, so the text is owned here instead.
class StringReadHandler : public CefReadHandler {
 public:
  explicit StringReadHandler(std::string data) : data_(std::move(data)) {}

  size_t Read(void* ptr, size_t size, size_t n) override {
    if (size == 0) {
      return 0;
    }
    const size_t available = position_ < data_.size() ? data_.size() - position_ : 0;
    const size_t count = std::min(size * n, available);
    std::memcpy(ptr, data_.data() + position_, count);
    position_ += count;
    return count / size;
  }

  int Seek(int64_t offset, int whence) override {
    int64_t base = 0;
    if (whence == SEEK_CUR) {
      base = static_cast<int64_t>(position_);
    } else if (whence == SEEK_END) {
      base = static_cast<int64_t>(data_.size());
    } else if (whence != SEEK_SET) {
      return -1;
    }
    const int64_t target = base + offset;
    if (target < 0 || target > static_cast<int64_t>(data_.size())) {
      return -1;
    }
    position_ = static_cast<size_t>(target);
    return 0;
  }

  int64_t Tell() override { return static_cast<int64_t>(position_); }
  int Eof() override { return position_ >= data_.size() ? 1 : 0; }
  bool MayBlock() override { return false; }

 private:
  const std::string data_;
  size_t position_ = 0;

  IMPLEMENT_REFCOUNTING(StringReadHandler);
};

// Runs a function on the thread it is posted to.
class CallbackTask : public CefTask {
 public:
  explicit CallbackTask(std::function<void()> callback)
      : callback_(std::move(callback)) {}

  void Execute() override { callback_(); }

 private:
  const std::function<void()> callback_;

  IMPLEMENT_REFCOUNTING(CallbackTask);
};

CefRefPtr<CefResourceHandler> HtmlResponse(const std::string& html) {
  return new CefStreamResourceHandler(
      "text/html",
      CefStreamReader::CreateForHandler(new StringReadHandler(html)));
}

// Answers with a 303 so that reloading the page does not submit the form again.
CefRefPtr<CefResourceHandler> RedirectResponse(const std::string& location) {
  CefResponse::HeaderMap headers;
  headers.emplace("Location", location);
  return new CefStreamResourceHandler(
      303, "See Other", "text/plain", headers,
      CefStreamReader::CreateForHandler(new StringReadHandler("")));
}

std::string UrlDecode(const std::string& text) {
  std::string out;
  out.reserve(text.size());
  for (size_t i = 0; i < text.size(); ++i) {
    const char c = text[i];
    if (c == '+') {
      out += ' ';
    } else if (c == '%' && i + 2 < text.size() &&
               std::isxdigit(static_cast<unsigned char>(text[i + 1])) &&
               std::isxdigit(static_cast<unsigned char>(text[i + 2]))) {
      out += static_cast<char>(std::stoi(text.substr(i + 1, 2), nullptr, 16));
      i += 2;
    } else {
      out += c;
    }
  }
  return out;
}

// Parses "a=1&b=2" from a form body. A repeated key keeps its last value.
std::map<std::string, std::string> ParseForm(const std::string& body) {
  std::map<std::string, std::string> fields;
  size_t start = 0;
  while (start <= body.size()) {
    size_t end = body.find('&', start);
    if (end == std::string::npos) {
      end = body.size();
    }
    const std::string pair = body.substr(start, end - start);
    const size_t equals = pair.find('=');
    if (equals != std::string::npos) {
      fields[UrlDecode(pair.substr(0, equals))] =
          UrlDecode(pair.substr(equals + 1));
    }
    start = end + 1;
  }
  return fields;
}

std::string ReadPostBody(CefRefPtr<CefRequest> request) {
  std::string body;
  CefRefPtr<CefPostData> post = request->GetPostData();
  if (!post) {
    return body;
  }
  CefPostData::ElementVector elements;
  post->GetElements(elements);
  for (CefRefPtr<CefPostDataElement> element : elements) {
    if (element->GetType() != PDE_TYPE_BYTES) {
      continue;
    }
    const size_t size = element->GetBytesCount();
    std::string chunk(size, '\0');
    element->GetBytes(size, chunk.data());
    body += chunk;
  }
  return body;
}


}  // namespace

PawNetSchemeHandlerFactory::PawNetSchemeHandlerFactory(const Settings& settings)
    : settings_(settings) {}

void PawNetSchemeHandlerFactory::SetSettingsListener(SettingsListener listener) {
  std::lock_guard<std::mutex> lock(mutex_);
  listener_ = std::move(listener);
}

Settings PawNetSchemeHandlerFactory::CurrentSettings() {
  std::lock_guard<std::mutex> lock(mutex_);
  return settings_;
}

CefRefPtr<CefResourceHandler> PawNetSchemeHandlerFactory::Create(
    CefRefPtr<CefBrowser> browser,
    CefRefPtr<CefFrame> frame,
    const CefString& scheme_name,
    CefRefPtr<CefRequest> request) {
  CefURLParts parts;
  if (!CefParseURL(request->GetURL(), parts)) {
    return nullptr;
  }
  const std::string host = CefString(&parts.host).ToString();
  const std::string path = CefString(&parts.path).ToString();
  const std::string query = CefString(&parts.query).ToString();

  if (host == "home") {
    return HtmlResponse(HomePageHtml(CurrentSettings()));
  }
  if (host == "settings" && path == "/save") {
    return HandleSave(request);
  }
  if (host == "bookmarks" && path == "/remove") {
    return HandleRemoveBookmark(request);
  }
  if (host == "history" && path == "/clear") {
    return HandleClearHistory(request);
  }
  if (host == "history") {
    return HtmlResponse(HistoryPageHtml(CurrentSettings(), LoadHistory(), {}));
  }
  if (host == "downloads") {
    return HtmlResponse(DownloadsPageHtml(CurrentSettings(), RecentDownloads()));
  }
  if (host == "bookmarks") {
    return HtmlResponse(
        BookmarksPageHtml(CurrentSettings(), LoadBookmarks(), {}));
  }
  if (host == "settings") {
    const bool saved = query.find("saved=1") != std::string::npos;
    return HtmlResponse(SettingsPageHtml(
        CurrentSettings(),
        {saved ? "Saved. Open home pages now use the new settings." : "", false}));
  }
  return nullptr;
}

CefRefPtr<CefResourceHandler> PawNetSchemeHandlerFactory::HandleSave(
    CefRefPtr<CefRequest> request) {
  const std::map<std::string, std::string> form =
      ParseForm(ReadPostBody(request));

  // Start from the current settings, so fields missing from the form keep
  // their values. Every value that is present is checked the same way as the
  // configuration file.
  Settings updated = CurrentSettings();
  std::vector<std::string> errors;
  const char* const kSimpleKeys[] = {
      "home_page",         "search_url",        "home_background",
      "accent_color",      "home_layout",       "home_greeting",
      "toolbar_color",     "active_tab_color",  "inactive_tab_color",
      "paw_details",       "mascot",            "history",
      "restore_session",
  };
  for (const char* key : kSimpleKeys) {
    const auto field = form.find(key);
    if (field != form.end() && !SetSetting(key, field->second, &updated)) {
      errors.push_back(std::string(key) + " has an invalid value.");
    }
  }

  const auto shortcuts = form.find("shortcuts");
  if (shortcuts != form.end()) {
    std::vector<Shortcut> parsed;
    size_t start = 0;
    const std::string& text = shortcuts->second;
    while (start < text.size()) {
      size_t end = text.find_first_of("\r\n", start);
      if (end == std::string::npos) {
        end = text.size();
      }
      const std::string line = text.substr(start, end - start);
      start = end + 1;
      const size_t first = line.find_first_not_of(" \t");
      if (first == std::string::npos) {
        continue;
      }
      Shortcut shortcut;
      if (ParseShortcut(line, &shortcut)) {
        parsed.push_back(shortcut);
      } else {
        errors.push_back("Shortcut line needs \"Name | address\": " + line);
      }
    }
    updated.shortcuts = parsed;
  }

  if (!errors.empty()) {
    std::string message;
    for (const std::string& error : errors) {
      message += error + " ";
    }
    return HtmlResponse(SettingsPageHtml(updated, {message, true}));
  }

  std::string error;
  if (!SaveSettings(updated, &error)) {
    return HtmlResponse(SettingsPageHtml(updated, {error, true}));
  }

  SettingsListener listener;
  {
    std::lock_guard<std::mutex> lock(mutex_);
    settings_ = updated;
    listener = listener_;
  }
  if (listener) {
    CefPostTask(TID_UI, new CallbackTask([listener, updated] {
                  listener(updated);
                }));
  }
  return RedirectResponse("pawnet://settings?saved=1");
}

CefRefPtr<CefResourceHandler> PawNetSchemeHandlerFactory::HandleRemoveBookmark(
    CefRefPtr<CefRequest> request) {
  const std::map<std::string, std::string> form =
      ParseForm(ReadPostBody(request));
  const auto url = form.find("url");
  if (url == form.end() || url->second.empty()) {
    return HtmlResponse(BookmarksPageHtml(CurrentSettings(), LoadBookmarks(),
                          {"Nothing was removed.", true}));
  }

  std::string error;
  if (!RemoveBookmark(url->second, &error)) {
    return HtmlResponse(BookmarksPageHtml(CurrentSettings(), LoadBookmarks(),
                          {error, true}));
  }
  return RedirectResponse("pawnet://bookmarks");
}

CefRefPtr<CefResourceHandler> PawNetSchemeHandlerFactory::HandleClearHistory(
    CefRefPtr<CefRequest> request) {
  std::string error;
  if (!ClearHistory(&error)) {
    return HtmlResponse(
        HistoryPageHtml(CurrentSettings(), LoadHistory(), {error, true}));
  }
  return RedirectResponse("pawnet://history");
}
