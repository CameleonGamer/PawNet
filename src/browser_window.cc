#include "src/browser_window.h"

#include <algorithm>
#include <filesystem>
#include <fstream>
#include <functional>
#include <iostream>
#include <iterator>
#include <utility>
#include <vector>

#include "include/cef_app.h"
#include "include/cef_command_line.h"
#include "include/cef_color_ids.h"
#include "include/cef_image.h"
#include "include/cef_parser.h"
#include "include/cef_task.h"
#include "include/views/cef_box_layout.h"
#include "include/views/cef_browser_view_delegate.h"
#include "include/views/cef_button_delegate.h"
#include "include/views/cef_fill_layout.h"
#include "include/views/cef_panel_delegate.h"
#include "include/views/cef_textfield_delegate.h"
#include "src/bookmarks.h"
#include "src/downloads.h"
#include "src/history.h"
#include "src/pawnet_client.h"
#include "src/session.h"

namespace {

const int kWindowWidth = 1200;
const int kWindowHeight = 800;
const int kReturnKeyCode = 0x0D;
const size_t kMaxTabTitleLength = 24;
const char kNewTabTitle[] = "New tab";
const char kStarEmpty[] = "\xE2\x98\x86";  // WHITE STAR
const char kStarFilled[] = "\xE2\x98\x85";  // BLACK STAR
const char kDownloadsIdle[] = "\xE2\x86\x93 Downloads";  // down arrow
const size_t kMaxDownloadLabelLength = 32;

// True when |text| starts with a scheme whose URL may contain spaces, such as
// data: URLs with inline HTML.
bool HasUrlSchemePrefix(const std::string& text) {
  static const char* const kSchemes[] = {"about:", "data:", "file:",
                                         "view-source:"};
  for (const char* scheme : kSchemes) {
    if (text.rfind(scheme, 0) == 0) {
      return true;
    }
  }
  return false;
}

// Turns the address bar's text into something to load: a URL as typed, a bare
// host (https is assumed), or otherwise a search query.
std::string ToNavigableUrl(const std::string& input,
                           const std::string& search_url) {
  const size_t first = input.find_first_not_of(" \t");
  if (first == std::string::npos) {
    return "";
  }
  const size_t last = input.find_last_not_of(" \t");
  const std::string text = input.substr(first, last - first + 1);

  if (text.find("://") != std::string::npos || HasUrlSchemePrefix(text)) {
    return text;
  }
  if (text.find(' ') == std::string::npos &&
      text.find('.') != std::string::npos) {
    return "https://" + text;
  }
  return search_url + CefURIEncode(text, true).ToString();
}

// Shortens |text| to |max_chars| characters, counting UTF-8 code points.
std::string Truncate(const std::string& text, size_t max_chars) {
  size_t chars = 0;
  for (size_t i = 0; i < text.size(); ++i) {
    // Continuation bytes (10xxxxxx) belong to the code point before them.
    if ((static_cast<unsigned char>(text[i]) & 0xC0) == 0x80) {
      continue;
    }
    if (chars == max_chars) {
      return text.substr(0, i) + "...";
    }
    ++chars;
  }
  return text;
}

// Loads the app icon that the build copies next to the executable. Returns
// null when it is missing, and the window then keeps the default icon.
CefRefPtr<CefImage> LoadAppIcon() {
  const std::string program =
      CefCommandLine::GetGlobalCommandLine()->GetProgram().ToString();
  const size_t slash = program.find_last_of('/');
  const std::string directory =
      slash == std::string::npos ? "" : program.substr(0, slash + 1);

  std::ifstream file(directory + "pawnet-256.png", std::ios::binary);
  if (!file) {
    return nullptr;
  }
  const std::string png((std::istreambuf_iterator<char>(file)),
                        std::istreambuf_iterator<char>());

  CefRefPtr<CefImage> image = CefImage::CreateImage();
  if (!image->AddPNG(1.0f, png.data(), png.size())) {
    return nullptr;
  }
  return image;
}

// Runs a callback when a button is pressed.
class CallbackButton : public CefButtonDelegate {
 public:
  explicit CallbackButton(std::function<void()> on_press)
      : on_press_(std::move(on_press)) {}

  void OnButtonPressed(CefRefPtr<CefButton> button) override { on_press_(); }

 private:
  const std::function<void()> on_press_;

  IMPLEMENT_REFCOUNTING(CallbackButton);
};

// Runs a callback with the typed text when Enter is pressed.
// Windows virtual key codes, which CEF reports on every platform.
const int kKeyTab = 0x09;
const int kKeyEscape = 0x1B;
const int kKeyLeft = 0x25;
const int kKeyRight = 0x27;
const int kKeyF5 = 0x74;
const int kKeyF12 = 0x7B;
const int kKeyPlus = 0xBB;      // "=" and "+" on the main keyboard
const int kKeyMinus = 0xBD;
const int kKeyPadPlus = 0x6B;
const int kKeyPadMinus = 0x6D;
const double kZoomStep = 0.5;
const cef_color_t kPrivateTabBackground = 0xFF4B2E5E;
const cef_color_t kPrivateTabText = 0xFFF3E8FF;
const size_t kMaxClosedTabs = 25;

bool IsKeyDown(const CefKeyEvent& event, int key) {
  return event.type == KEYEVENT_RAWKEYDOWN && event.windows_key_code == key;
}

// Lets a textfield react to keys and to edits through callbacks.
class FieldDelegate : public CefTextfieldDelegate {
 public:
  using KeyHandler =
      std::function<bool(CefRefPtr<CefTextfield>, const CefKeyEvent&)>;
  using ChangeHandler = std::function<void(CefRefPtr<CefTextfield>)>;

  FieldDelegate(KeyHandler on_key, ChangeHandler on_change)
      : on_key_(std::move(on_key)), on_change_(std::move(on_change)) {}

  bool OnKeyEvent(CefRefPtr<CefTextfield> textfield,
                  const CefKeyEvent& event) override {
    return on_key_ && on_key_(textfield, event);
  }

  void OnAfterUserAction(CefRefPtr<CefTextfield> textfield) override {
    if (on_change_) {
      on_change_(textfield);
    }
  }

 private:
  const KeyHandler on_key_;
  const ChangeHandler on_change_;

  IMPLEMENT_REFCOUNTING(FieldDelegate);
};

class CallbackTask : public CefTask {
 public:
  explicit CallbackTask(std::function<void()> callback)
      : callback_(std::move(callback)) {}

  void Execute() override { callback_(); }

 private:
  const std::function<void()> callback_;

  IMPLEMENT_REFCOUNTING(CallbackTask);
};

// DevTools only supports the Chrome runtime, unlike the tabs.
class DevToolsViewDelegate : public CefBrowserViewDelegate {
 public:
  cef_runtime_style_t GetBrowserRuntimeStyle() override {
    return CEF_RUNTIME_STYLE_CHROME;
  }

 private:
  IMPLEMENT_REFCOUNTING(DevToolsViewDelegate);
};

// Keeps each tab's BrowserView on the Alloy runtime, matching the window.
class AlloyBrowserViewDelegate : public CefBrowserViewDelegate {
 public:
  cef_runtime_style_t GetBrowserRuntimeStyle() override {
    return CEF_RUNTIME_STYLE_ALLOY;
  }

  // DevTools opens as a popup of the tab, in a window CEF creates for it.
  CefRefPtr<CefBrowserViewDelegate> GetDelegateForPopupBrowserView(
      CefRefPtr<CefBrowserView> browser_view,
      const CefBrowserSettings& settings,
      CefRefPtr<CefClient> client,
      bool is_devtools) override {
    if (is_devtools) {
      return new DevToolsViewDelegate;
    }
    return this;
  }

 private:
  IMPLEMENT_REFCOUNTING(AlloyBrowserViewDelegate);
};

// Keeps a panel's background color. CEF resets it on every theme change, so
// the color is applied again each time. The color is shared with the window,
// which changes it when settings are saved.
class PanelColorDelegate : public CefPanelDelegate {
 public:
  explicit PanelColorDelegate(std::shared_ptr<cef_color_t> color)
      : color_(std::move(color)) {}

  void OnThemeChanged(CefRefPtr<CefView> view) override {
    view->SetBackgroundColor(*color_);
  }

 private:
  const std::shared_ptr<cef_color_t> color_;

  IMPLEMENT_REFCOUNTING(PanelColorDelegate);
};

bool IsDarkColor(cef_color_t color) {
  const double red = (color >> 16) & 0xFF;
  const double green = (color >> 8) & 0xFF;
  const double blue = color & 0xFF;
  return (0.299 * red + 0.587 * green + 0.114 * blue) / 255 < 0.5;
}

// |amount| of |to| mixed into |from|, as an opaque colour.
cef_color_t MixColors(cef_color_t from, cef_color_t to, double amount) {
  cef_color_t result = 0xFF000000;
  for (int shift = 0; shift <= 16; shift += 8) {
    const double a = (from >> shift) & 0xFF;
    const double b = (to >> shift) & 0xFF;
    result |= static_cast<cef_color_t>(a + (b - a) * amount + 0.5) << shift;
  }
  return result;
}

// "#RRGGBB", already checked when the settings were read.
cef_color_t HexToColor(const std::string& hex) {
  return 0xFF000000 |
         static_cast<cef_color_t>(std::stoul(hex.substr(1), nullptr, 16));
}

CefRefPtr<CefLabelButton> MakeButton(const std::string& text,
                                     std::function<void()> on_press) {
  return CefLabelButton::CreateLabelButton(
      new CallbackButton(std::move(on_press)), text);
}

}  // namespace

// static
BrowserWindow* BrowserWindow::Create(const Settings& settings) {
  CefRefPtr<BrowserWindow> window(new BrowserWindow(settings));
  window->self_ = window;
  CefWindow::CreateTopLevelWindow(window.get());
  return window.get();
}

BrowserWindow::BrowserWindow(const Settings& settings)
    : settings_(settings),
      toolbar_color_(std::make_shared<cef_color_t>(settings.toolbar_color)) {}

void BrowserWindow::ApplySettings(const Settings& settings) {
  settings_ = settings;
  *toolbar_color_ = settings.toolbar_color;
  toolbar_->SetBackgroundColor(settings.toolbar_color);
  tab_strip_->SetBackgroundColor(settings.toolbar_color);
  find_bar_->SetBackgroundColor(settings.toolbar_color);
  ApplyThemeColors(window_);
  window_->ThemeChanged();
  ApplyChromeColors();

  // Recolours the tab buttons with the new text colours.
  if (!tabs_.empty()) {
    ActivateTab(active_tab_);
  }

  // Home pages are built when loaded, so open ones are reloaded to show the
  // new background, accent, shortcuts and layout.
  for (const Tab& tab : tabs_) {
    CefRefPtr<CefBrowser> browser = tab.view->GetBrowser();
    if (browser && tab.url.rfind("pawnet://home", 0) == 0) {
      browser->Reload();
    }
  }
}

void BrowserWindow::OnWindowCreated(CefRefPtr<CefWindow> window) {
  window_ = window;
  window_->SetTitle("PawNet");
  if (CefRefPtr<CefImage> icon = LoadAppIcon()) {
    window_->SetWindowIcon(icon);
    window_->SetWindowAppIcon(icon);
  }
  window_->SetToFillLayout();

  BuildUi();

  window_->CenterWindow(CefSize(kWindowWidth, kWindowHeight));
  window_->Show();

  OpenStartTabs();
}

void BrowserWindow::OnWindowDestroyed(CefRefPtr<CefWindow> window) {
  // Release the window reference so the window and this delegate can be freed.
  window_ = nullptr;
  window_destroyed_ = true;
  FinishIfDone();
}

bool BrowserWindow::CanClose(CefRefPtr<CefWindow> window) {
  // Ask every page first: a beforeunload prompt makes TryCloseBrowser() return
  // false, which cancels the window close. After the user confirms, CEF calls
  // CanClose() again and the pages are ready.
  for (const Tab& tab : tabs_) {
    CefRefPtr<CefBrowser> browser = tab.view->GetBrowser();
    if (browser && !browser->GetHost()->TryCloseBrowser()) {
      return false;
    }
  }
  if (settings_.restore_session) {
    std::vector<std::string> urls;
    for (const Tab& tab : tabs_) {
      if (!tab.is_private && !tab.url.empty()) {
        urls.push_back(tab.url);
      }
    }
    std::string error;
    if (!SaveSession(urls, &error)) {
      std::cerr << error << "\n";
    }
  }
  // Leave the views in the window: destroying the window destroys them, and
  // each browser then reports OnBrowserClosed().
  return true;
}

void BrowserWindow::OnFullscreenModeChanged(bool fullscreen) {
  // Hide the toolbar and tab strip so the page can use the whole screen.
  toolbar_->SetVisible(!fullscreen);
  tab_strip_->SetVisible(!fullscreen);
  window_->SetFullscreen(fullscreen);
}

void BrowserWindow::BuildUi() {
  // Toolbar: close tab, new tab, then the address bar, which takes the rest of
  // the width. The actions stay visible even when many tabs overflow the strip.
  address_bar_ = CefTextfield::CreateTextfield(new FieldDelegate(
      [this](CefRefPtr<CefTextfield> field, const CefKeyEvent& event) {
        if (IsKeyDown(event, kReturnKeyCode)) {
          NavigateActiveTab(field->GetText().ToString());
          return true;
        }
        return HandleShortcut(event);
      },
      nullptr));
  address_bar_->SetPlaceholderText("Search or enter an address");

  CefBoxLayoutSettings row;
  row.horizontal = true;
  row.inside_border_insets = {8, 8, 8, 8};
  row.between_child_spacing = 8;
  row.cross_axis_alignment = CEF_AXIS_ALIGNMENT_STRETCH;

  toolbar_ = CefPanel::CreatePanel(
      new PanelColorDelegate(toolbar_color_));
  CefRefPtr<CefBoxLayout> toolbar_layout = toolbar_->SetToBoxLayout(row);
  toolbar_->SetBackgroundColor(settings_.toolbar_color);
  toolbar_->AddChildView(ChromeButton("x", [this] { CloseActiveTab(); }));
  toolbar_->AddChildView(
      ChromeButton("+", [this] { OpenTab(settings_.home_page); }));
  struct ToolbarAction {
    const char* label;
    const char* tooltip;
    std::function<void()> action;
  };
  const ToolbarAction actions[] = {
      {"Private", "New private tab (Ctrl+Shift+N)",
       [this] { OpenTab(settings_.home_page, true); }},
      {"\xE2\x86\x90", "Back (Alt+Left)",
       [this] {
         if (CefRefPtr<CefBrowser> browser = ActiveBrowser()) browser->GoBack();
       }},
      {"\xE2\x86\x92", "Forward (Alt+Right)",
       [this] {
         if (CefRefPtr<CefBrowser> browser = ActiveBrowser()) browser->GoForward();
       }},
      {"\xE2\x86\xBB", "Reload (Ctrl+R)",
       [this] {
         if (CefRefPtr<CefBrowser> browser = ActiveBrowser()) browser->Reload();
       }},
  };
  for (const ToolbarAction& item : actions) {
    CefRefPtr<CefLabelButton> button = ChromeButton(item.label, item.action);
    button->SetTooltipText(item.tooltip);
    button->SetAccessibleName(item.tooltip);
    toolbar_->AddChildView(button);
  }
  toolbar_->AddChildView(address_bar_);
  bookmark_button_ =
      ChromeButton(kStarEmpty, [this] { ToggleBookmarkForActiveTab(); });
  toolbar_->AddChildView(bookmark_button_);
  download_button_ =
      ChromeButton(kDownloadsIdle, [this] { OpenDownloadsPage(); });
  toolbar_->AddChildView(download_button_);
  toolbar_layout->SetFlexForView(address_bar_, 1);

  // Tab strip: one button per tab, added by OpenTab().
  tab_strip_ = CefPanel::CreatePanel(
      new PanelColorDelegate(toolbar_color_));
  tab_strip_->SetToBoxLayout(row);
  tab_strip_->SetBackgroundColor(settings_.toolbar_color);

  // Find bar, shown by Ctrl+F: search field, match count, previous, next, close.
  find_field_ = CefTextfield::CreateTextfield(new FieldDelegate(
      [this](CefRefPtr<CefTextfield> field, const CefKeyEvent& event) {
        if (IsKeyDown(event, kReturnKeyCode)) {
          FindInPage(!(event.modifiers & EVENTFLAG_SHIFT_DOWN));
          return true;
        }
        if (IsKeyDown(event, kKeyEscape)) {
          HideFindBar();
          return true;
        }
        return HandleShortcut(event);
      },
      [this](CefRefPtr<CefTextfield> field) { FindInPage(true); }));
  find_field_->SetPlaceholderText("Find in page");
  find_count_ = ChromeButton("", [] {});
  find_bar_ = CefPanel::CreatePanel(new PanelColorDelegate(toolbar_color_));
  CefRefPtr<CefBoxLayout> find_layout = find_bar_->SetToBoxLayout(row);
  find_bar_->SetBackgroundColor(settings_.toolbar_color);
  find_bar_->AddChildView(find_field_);
  find_bar_->AddChildView(find_count_);
  find_bar_->AddChildView(ChromeButton("\xE2\x86\x91", [this] { FindInPage(false); }));
  find_bar_->AddChildView(ChromeButton("\xE2\x86\x93", [this] { FindInPage(true); }));
  find_bar_->AddChildView(ChromeButton("x", [this] { HideFindBar(); }));
  find_layout->SetFlexForView(find_field_, 1);
  find_bar_->SetVisible(false);

  content_ = CefPanel::CreatePanel(nullptr);
  content_->SetToFillLayout();

  CefBoxLayoutSettings column;
  column.horizontal = false;
  column.cross_axis_alignment = CEF_AXIS_ALIGNMENT_STRETCH;

  CefRefPtr<CefPanel> root = CefPanel::CreatePanel(nullptr);
  CefRefPtr<CefBoxLayout> root_layout = root->SetToBoxLayout(column);
  root->AddChildView(toolbar_);
  root->AddChildView(tab_strip_);
  root->AddChildView(find_bar_);
  root->AddChildView(content_);
  root_layout->SetFlexForView(content_, 1);

  window_->AddChildView(root);
  ApplyThemeColors(window_);
  window_->ThemeChanged();
  ApplyChromeColors();
}

CefRefPtr<CefLabelButton> BrowserWindow::ChromeButton(
    const std::string& text,
    std::function<void()> on_press) {
  CefRefPtr<CefLabelButton> button = MakeButton(text, std::move(on_press));
  chrome_buttons_.push_back(button);
  return button;
}

namespace {

// The browser's colours, derived from the toolbar colour so that any toolbar
// colour the user picks stays readable.
struct ChromePalette {
  cef_color_t background;
  cef_color_t text;
  cef_color_t muted;
  cef_color_t field;
  cef_color_t outline;
  cef_color_t selection;
};

ChromePalette PaletteFor(const Settings& settings) {
  ChromePalette palette;
  palette.background = settings.toolbar_color;
  const bool dark = IsDarkColor(palette.background);
  palette.text = dark ? 0xFFF4EEE8 : 0xFF1F1B22;
  palette.muted = dark ? 0xFFA89F99 : 0xFF6B6470;
  palette.field =
      dark ? MixColors(palette.background, 0xFFFFFFFF, 0.07) : 0xFFFFFFFF;
  palette.outline = MixColors(palette.background, palette.text, 0.18);
  palette.selection =
      MixColors(palette.field, HexToColor(settings.accent_color), 0.45);
  return palette;
}

}  // namespace

void BrowserWindow::ApplyThemeColors(CefRefPtr<CefWindow> window) {
  // Textfields take their colours from the window theme only.
  const ChromePalette palette = PaletteFor(settings_);
  window->SetThemeColor(CEF_ColorPrimaryBackground, palette.background);
  window->SetThemeColor(CEF_ColorPrimaryForeground, palette.text);
  window->SetThemeColor(CEF_ColorButtonForeground, palette.text);
  window->SetThemeColor(CEF_ColorTextfieldBackground, palette.field);
  window->SetThemeColor(CEF_ColorTextfieldForeground, palette.text);
  window->SetThemeColor(CEF_ColorTextfieldForegroundPlaceholder, palette.muted);
  window->SetThemeColor(CEF_ColorTextfieldSelectionBackground, palette.selection);
  window->SetThemeColor(CEF_ColorTextfieldSelectionForeground, palette.text);
  window->SetThemeColor(CEF_ColorTextfieldOutline, palette.outline);
  window->SetThemeColor(CEF_ColorFocusableBorderFocused,
                        HexToColor(settings_.accent_color));
}

void BrowserWindow::ApplyChromeColors() {
  const ChromePalette palette = PaletteFor(settings_);
  for (CefRefPtr<CefLabelButton>& button : chrome_buttons_) {
    button->SetEnabledTextColors(palette.text);
    button->SetTextColor(CEF_BUTTON_STATE_DISABLED, palette.muted);
  }
}

void BrowserWindow::OnThemeColorsChanged(CefRefPtr<CefWindow> window,
                                         bool chrome_theme) {
  // The native theme changed and reset every colour: set PawNet's again.
  ApplyThemeColors(window);
  if (address_bar_) {
    ApplyChromeColors();
  }
}

void BrowserWindow::OpenTab(const std::string& url, bool is_private) {
  const int id = next_tab_id_++;

  // An empty cache path keeps cookies, storage and cache in memory, so they
  // are gone when the browser closes.
  if (is_private && !private_context_) {
    private_context_ =
        CefRequestContext::CreateContext(CefRequestContextSettings(), nullptr);
  }

  CefRefPtr<CefClient> client(new PawNetClient(this, id));
  CefRefPtr<CefBrowserView> view = CefBrowserView::CreateBrowserView(
      client, url, CefBrowserSettings(), nullptr,
      is_private ? private_context_ : nullptr, new AlloyBrowserViewDelegate);

  CefRefPtr<CefLabelButton> button = MakeButton(
      kNewTabTitle, [this, id] { ActivateTab(IndexOfTab(id)); });

  tab_strip_->AddChildViewAt(button, static_cast<int>(tabs_.size()));
  content_->AddChildView(view);
  if (is_private) {
    button->SetBackgroundColor(kPrivateTabBackground);
  }
  tabs_.push_back({id, url, "", view, button, is_private});
  ++open_browsers_;

  ActivateTab(tabs_.size() - 1);
}

void BrowserWindow::ActivateTab(size_t index) {
  if (index >= tabs_.size()) {
    return;
  }
  // A search belongs to the page it was made in.
  if (index != active_tab_ && find_bar_->IsVisible()) {
    HideFindBar();
  }
  active_tab_ = index;

  for (size_t i = 0; i < tabs_.size(); ++i) {
    const bool active = i == index;
    tabs_[i].view->SetVisible(active);
    cef_color_t text =
        active ? settings_.active_tab_color : settings_.inactive_tab_color;
    if (tabs_[i].is_private) {
      text = active ? kPrivateTabText : (kPrivateTabText & 0x00FFFFFF) | 0xA0000000;
    }
    tabs_[i].button->SetTextColor(CEF_BUTTON_STATE_NORMAL, text);
  }

  address_bar_->SetText(tabs_[index].url);
  tabs_[index].view->RequestFocus();
  UpdateBookmarkButton();
}

void BrowserWindow::CloseActiveTab() {
  if (tabs_.empty()) {
    return;
  }
  // Keep this object alive: closing the last tab can finish the application
  // before this function returns.
  CefRefPtr<BrowserWindow> keep_alive(this);

  const Tab& closing = tabs_[active_tab_];
  if (!closing.is_private && !closing.url.empty()) {
    closed_tabs_.push_back(closing.url);
    if (closed_tabs_.size() > kMaxClosedTabs) {
      closed_tabs_.erase(closed_tabs_.begin());
    }
  }
  RemoveTabAndShowNeighbour(active_tab_);
  if (tabs_.empty()) {
    window_->Close();
  }
}

void BrowserWindow::RemoveTab(size_t index) {
  // Alloy style: a browser is destroyed when its BrowserView is removed from
  // the window and released. CloseBrowser() is not used for single tabs, since
  // it would route the close through the window.
  Tab tab = tabs_[index];
  content_->RemoveChildView(tab.view);
  tab_strip_->RemoveChildView(tab.button);
  tabs_.erase(tabs_.begin() + index);
}

void BrowserWindow::RemoveTabAndShowNeighbour(size_t index) {
  const bool was_active = index == active_tab_;
  RemoveTab(index);
  if (tabs_.empty()) {
    return;
  }
  if (index < active_tab_) {
    --active_tab_;
  }
  if (was_active || active_tab_ >= tabs_.size()) {
    ActivateTab(std::min(active_tab_, tabs_.size() - 1));
  }
}

void BrowserWindow::OnDownloadUpdated(CefRefPtr<CefDownloadItem> download_item) {
  // The saved path has the final name, which can differ from the suggestion.
  std::string name =
      std::filesystem::path(download_item->GetFullPath().ToString())
          .filename()
          .string();
  if (name.empty()) {
    name = download_item->GetSuggestedFileName().ToString();
  }

  DownloadRecord record;
  record.id = download_item->GetId();
  record.name = name;
  record.path = download_item->GetFullPath().ToString();
  record.percent = download_item->GetPercentComplete();
  record.received_bytes = download_item->GetReceivedBytes();
  if (download_item->IsComplete()) {
    record.status = "saved";
  } else if (download_item->IsCanceled()) {
    record.status = "cancelled";
  } else if (download_item->IsInterrupted()) {
    record.status = "failed";
  } else {
    record.status = "downloading";
  }
  RecordDownload(record);

  const std::string shown =
      record.status == "downloading" && record.percent >= 0
          ? std::to_string(record.percent) + "%"
          : record.status;
  download_button_->SetText(Truncate(
      std::string("\xE2\x86\x93 ") + name + " " + shown,
      kMaxDownloadLabelLength));
}

void BrowserWindow::OpenDownloadsPage() {
  OpenTab("pawnet://downloads");
}

void BrowserWindow::OnPageLoaded(int tab_id, const std::string& url) {
  const size_t index = IndexOfTab(tab_id);
  // Only web pages are recorded: not internal pages, files or data: URLs.
  const bool web_page =
      url.rfind("http://", 0) == 0 || url.rfind("https://", 0) == 0;
  if (index == tabs_.size() || !settings_.history || !web_page ||
      tabs_[index].is_private) {
    return;
  }
  std::string error;
  if (!AddHistoryEntry(tabs_[index].title, url, &error)) {
    std::cerr << error << "\n";
  }
}

void BrowserWindow::NavigateActiveTab(const std::string& input) {
  const std::string url = ToNavigableUrl(input, settings_.search_url);
  if (url.empty() || tabs_.empty()) {
    return;
  }
  CefRefPtr<CefBrowser> browser = tabs_[active_tab_].view->GetBrowser();
  if (browser) {
    browser->GetMainFrame()->LoadURL(url);
  }
  tabs_[active_tab_].view->RequestFocus();
}

void BrowserWindow::OnTitleChanged(int tab_id, const std::string& title) {
  const size_t index = IndexOfTab(tab_id);
  if (index == tabs_.size()) {
    return;
  }
  tabs_[index].title = title;
  if (settings_.history && !title.empty() && !tabs_[index].is_private) {
    std::string error;
    if (!UpdateLatestHistoryTitle(tabs_[index].url, title, &error)) {
      std::cerr << error << "\n";
    }
  }
  const std::string& label = title.empty() ? tabs_[index].url : title;
  tabs_[index].button->SetText(Truncate(label, kMaxTabTitleLength));
}

void BrowserWindow::OnAddressChanged(int tab_id, const std::string& url) {
  const size_t index = IndexOfTab(tab_id);
  if (index == tabs_.size()) {
    return;
  }
  tabs_[index].url = url;
  if (index == active_tab_) {
    address_bar_->SetText(url);
    UpdateBookmarkButton();
  }
}

void BrowserWindow::UpdateBookmarkButton() {
  if (tabs_.empty()) {
    return;
  }
  const bool bookmarked = IsBookmarked(tabs_[active_tab_].url);
  bookmark_button_->SetText(bookmarked ? kStarFilled : kStarEmpty);
}

void BrowserWindow::ToggleBookmarkForActiveTab() {
  if (tabs_.empty()) {
    return;
  }
  const Tab& tab = tabs_[active_tab_];
  bool bookmarked = false;
  std::string error;
  if (!ToggleBookmark(tab.title, tab.url, &bookmarked, &error)) {
    std::cerr << error << "\n";
  }
  UpdateBookmarkButton();
}

void BrowserWindow::OnBrowserClosed() {
  --open_browsers_;
  FinishIfDone();
}

void BrowserWindow::FinishIfDone() {
  if (!window_destroyed_ || open_browsers_ > 0) {
    return;
  }
  CefQuitMessageLoop();
  // Releasing the last reference may delete this object, so nothing after it.
  self_ = nullptr;
}

size_t BrowserWindow::IndexOfTab(int tab_id) const {
  for (size_t i = 0; i < tabs_.size(); ++i) {
    if (tabs_[i].id == tab_id) {
      return i;
    }
  }
  return tabs_.size();
}

void BrowserWindow::OpenStartTabs() {
  if (settings_.restore_session) {
    const std::vector<std::string> urls = LoadSession();
    for (const std::string& url : urls) {
      OpenTab(url);
    }
    if (!urls.empty()) {
      ActivateTab(0);
      return;
    }
  }
  OpenTab(settings_.home_page);
}

void BrowserWindow::OpenPopupTab(int opener_tab_id, const std::string& url) {
  const size_t opener = IndexOfTab(opener_tab_id);
  OpenTab(url, opener != tabs_.size() && tabs_[opener].is_private);
}

CefRefPtr<CefBrowser> BrowserWindow::ActiveBrowser() {
  if (tabs_.empty()) {
    return nullptr;
  }
  return tabs_[active_tab_].view->GetBrowser();
}

void BrowserWindow::Post(std::function<void()> task) {
  CefPostTask(TID_UI, new CallbackTask(std::move(task)));
}

bool BrowserWindow::HandleShortcut(const CefKeyEvent& event) {
  if (event.type != KEYEVENT_RAWKEYDOWN) {
    return false;
  }
  const bool ctrl = event.modifiers & EVENTFLAG_CONTROL_DOWN;
  const bool shift = event.modifiers & EVENTFLAG_SHIFT_DOWN;
  const bool alt = event.modifiers & EVENTFLAG_ALT_DOWN;
  const int key = event.windows_key_code;

  std::function<void()> action;
  if (ctrl && !shift && key == 'T') {
    action = [this] { OpenTab(settings_.home_page); };
  } else if (ctrl && shift && key == 'T') {
    action = [this] { ReopenClosedTab(); };
  } else if (ctrl && shift && key == 'N') {
    action = [this] { OpenTab(settings_.home_page, true); };
  } else if (ctrl && key == 'W') {
    action = [this] { CloseActiveTab(); };
  } else if (ctrl && key == 'L') {
    action = [this] { FocusAddressBar(); };
  } else if ((ctrl && key == 'R') || key == kKeyF5) {
    action = [this] {
      if (CefRefPtr<CefBrowser> browser = ActiveBrowser()) browser->Reload();
    };
  } else if (ctrl && key == kKeyTab) {
    action = [this, shift] { SelectTabOffset(shift ? -1 : 1); };
  } else if (alt && key == kKeyLeft) {
    action = [this] {
      if (CefRefPtr<CefBrowser> browser = ActiveBrowser()) browser->GoBack();
    };
  } else if (alt && key == kKeyRight) {
    action = [this] {
      if (CefRefPtr<CefBrowser> browser = ActiveBrowser()) browser->GoForward();
    };
  } else if (ctrl && key == 'F') {
    action = [this] { ShowFindBar(); };
  } else if (ctrl && (key == kKeyPlus || key == kKeyPadPlus)) {
    action = [this] { Zoom(kZoomStep); };
  } else if (ctrl && (key == kKeyMinus || key == kKeyPadMinus)) {
    action = [this] { Zoom(-kZoomStep); };
  } else if (ctrl && key == '0') {
    action = [this] { Zoom(0); };
  } else if (key == kKeyF12) {
    action = [this] { ShowDevTools(); };
  } else if (key == kKeyEscape && find_bar_->IsVisible()) {
    action = [this] { HideFindBar(); };
  } else {
    return false;
  }
  Post(std::move(action));
  return true;
}

void BrowserWindow::SelectTabOffset(int offset) {
  if (tabs_.empty()) {
    return;
  }
  const int count = static_cast<int>(tabs_.size());
  const int index = (static_cast<int>(active_tab_) + offset % count + count) % count;
  ActivateTab(static_cast<size_t>(index));
}

void BrowserWindow::FocusAddressBar() {
  address_bar_->RequestFocus();
  address_bar_->SelectAll(false);
}

void BrowserWindow::ShowFindBar() {
  find_bar_->SetVisible(true);
  find_field_->RequestFocus();
  find_field_->SelectAll(false);
}

void BrowserWindow::HideFindBar() {
  if (CefRefPtr<CefBrowser> browser = ActiveBrowser()) {
    browser->GetHost()->StopFinding(true);
  }
  last_find_text_.clear();
  find_count_->SetText("");
  find_bar_->SetVisible(false);
  if (!tabs_.empty()) {
    tabs_[active_tab_].view->RequestFocus();
  }
}

void BrowserWindow::FindInPage(bool forward) {
  CefRefPtr<CefBrowser> browser = ActiveBrowser();
  if (!browser) {
    return;
  }
  const std::string text = find_field_->GetText().ToString();
  if (text.empty()) {
    browser->GetHost()->StopFinding(true);
    last_find_text_.clear();
    find_count_->SetText("");
    return;
  }
  // Same text: move to the next match. New text: start a new search.
  const bool find_next = text == last_find_text_;
  last_find_text_ = text;
  browser->GetHost()->Find(text, forward, /*matchCase=*/false, find_next);
}

void BrowserWindow::OnFindResult(int tab_id,
                                 int active_match,
                                 int match_count) {
  if (tabs_.empty() || tabs_[active_tab_].id != tab_id ||
      !find_bar_->IsVisible()) {
    return;
  }
  // Until a match is selected (with Enter or the arrows), only the total is
  // known.
  std::string text;
  if (match_count <= 0) {
    text = "No matches";
  } else if (active_match <= 0) {
    text = std::to_string(match_count) +
           (match_count == 1 ? " match" : " matches");
  } else {
    text = std::to_string(active_match) + " / " + std::to_string(match_count);
  }
  find_count_->SetText(text);
}

void BrowserWindow::Zoom(double delta) {
  CefRefPtr<CefBrowser> browser = ActiveBrowser();
  if (!browser) {
    return;
  }
  CefRefPtr<CefBrowserHost> host = browser->GetHost();
  host->SetZoomLevel(delta == 0 ? 0 : host->GetZoomLevel() + delta);
}

void BrowserWindow::ShowDevTools() {
  CefRefPtr<CefBrowser> browser = ActiveBrowser();
  if (!browser) {
    return;
  }
  // DevTools opens in its own window. CEF only supports the Chrome runtime
  // for it.
  CefWindowInfo window_info;
  window_info.runtime_style = CEF_RUNTIME_STYLE_CHROME;
  browser->GetHost()->ShowDevTools(window_info, nullptr, CefBrowserSettings(),
                                   CefPoint());
}

void BrowserWindow::ReopenClosedTab() {
  if (closed_tabs_.empty()) {
    return;
  }
  const std::string url = closed_tabs_.back();
  closed_tabs_.pop_back();
  OpenTab(url);
}
